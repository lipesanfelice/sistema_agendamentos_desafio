package br.com.agendaexames.exception;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.context.TestComponent;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import br.com.agendaexames.domain.StatusAgendamento;
import br.com.agendaexames.support.RelogioFixoConfig;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Valid;
import jakarta.validation.Validator;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Testa o GlobalExceptionHandler pela camada web (MockMvc), sem banco: @WebMvcTest não sobe datasource.
 * O FakeController abaixo existe só aqui e lança cada tipo de exceção que o handler precisa traduzir.
 */
@WebMvcTest(controllers = GlobalExceptionHandlerTest.FakeController.class)
@Import({ GlobalExceptionHandlerTest.FakeController.class, RelogioFixoConfig.class })
class GlobalExceptionHandlerTest {

    @Autowired
    private MockMvc mockMvc;

    @Nested
    class ExcecoesDeNegocio {

        @Test
        void recursoNaoEncontradoVira404() throws Exception {
            mockMvc.perform(get("/fake/nao-encontrado"))
                    .andExpect(status().isNotFound())
                    .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                    .andExpect(jsonPath("$.type").value("https://agenda-exames/erros/paciente_nao_encontrado"))
                    .andExpect(jsonPath("$.title").value("Recurso não encontrado"))
                    .andExpect(jsonPath("$.status").value(404))
                    .andExpect(jsonPath("$.detail").value("Paciente 99 não encontrado."))
                    .andExpect(jsonPath("$.instance").value("/fake/nao-encontrado"))
                    .andExpect(jsonPath("$.codigo").value("PACIENTE_NAO_ENCONTRADO"))
                    .andExpect(jsonPath("$.timestamp").value("2027-01-15T12:00:00-03:00"));
        }

        @Test
        void conflitoVira409() throws Exception {
            mockMvc.perform(get("/fake/conflito"))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.title").value("Conflito com dados existentes"))
                    .andExpect(jsonPath("$.codigo").value("CPF_DUPLICADO"))
                    .andExpect(jsonPath("$.detail").value("Já existe paciente com este CPF."));
        }

        @Test
        void regraDeNegocioVira422() throws Exception {
            mockMvc.perform(get("/fake/regra"))
                    .andExpect(status().isUnprocessableEntity())
                    .andExpect(jsonPath("$.title").value("Regra de negócio violada"))
                    .andExpect(jsonPath("$.codigo").value("SALA_INATIVA"))
                    .andExpect(jsonPath("$.detail").value("A Sala RX 2 está inativa."));
        }
    }

    @Nested
    class ValidacaoDoCorpo {

        @Test
        void listaUmErroPorCampoEmOrdemAlfabetica() throws Exception {
            mockMvc.perform(post("/fake/corpo").contentType(MediaType.APPLICATION_JSON)
                            .content("{\"nome\": \"\", \"dataNascimento\": null}"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.codigo").value("VALIDACAO"))
                    .andExpect(jsonPath("$.detail").value("Um ou mais campos são inválidos."))
                    .andExpect(jsonPath("$.erros", hasSize(2)))
                    .andExpect(jsonPath("$.erros[0].campo").value("dataNascimento"))
                    .andExpect(jsonPath("$.erros[0].mensagem").value("A data de nascimento é obrigatória."))
                    .andExpect(jsonPath("$.erros[1].campo").value("nome"))
                    // Dois erros no mesmo campo viram um item só, com as mensagens unidas.
                    .andExpect(jsonPath("$.erros[1].mensagem")
                            .value("O nome deve ter ao menos 3 caracteres. O nome é obrigatório."));
        }

        @Test
        void enumInvalidoListaOsValoresAceitos() throws Exception {
            mockMvc.perform(post("/fake/corpo").contentType(MediaType.APPLICATION_JSON)
                            .content("{\"nome\": \"Ana\", \"dataNascimento\": \"1990-05-05\", \"status\": \"XPTO\"}"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.codigo").value("CORPO_INVALIDO"))
                    .andExpect(jsonPath("$.detail").value("Valor 'XPTO' inválido para status. "
                            + "Valores aceitos: AGENDADO, CONFIRMADO, REALIZADO, CANCELADO."));
        }

        @Test
        void dataEmFormatoErradoInformaOFormatoEsperado() throws Exception {
            mockMvc.perform(post("/fake/corpo").contentType(MediaType.APPLICATION_JSON)
                            .content("{\"nome\": \"Ana\", \"dataNascimento\": \"05/05/1990\"}"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.codigo").value("CORPO_INVALIDO"))
                    .andExpect(jsonPath("$.detail")
                            .value("Valor '05/05/1990' inválido para dataNascimento. Formato esperado: yyyy-MM-dd."));
        }

        @Test
        void dataHoraEmFormatoErradoInformaOFormatoEsperado() throws Exception {
            mockMvc.perform(post("/fake/corpo").contentType(MediaType.APPLICATION_JSON)
                            .content("{\"nome\": \"Ana\", \"dataNascimento\": \"1990-05-05\", \"inicio\": \"10/12/2027 08:00\"}"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.detail").value(
                            "Valor '10/12/2027 08:00' inválido para inicio. Formato esperado: yyyy-MM-dd'T'HH:mm:ss."));
        }

        @Test
        void valorDeTipoErradoEmCampoNumericoInformaOCampo() throws Exception {
            mockMvc.perform(post("/fake/corpo").contentType(MediaType.APPLICATION_JSON)
                            .content("{\"nome\": \"Ana\", \"dataNascimento\": \"1990-05-05\", \"pacienteId\": \"abc\"}"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.codigo").value("CORPO_INVALIDO"))
                    .andExpect(jsonPath("$.detail").value("Valor 'abc' inválido para pacienteId."));
        }

        @Test
        void jsonMalformado() throws Exception {
            mockMvc.perform(post("/fake/corpo").contentType(MediaType.APPLICATION_JSON).content("{\"nome\": "))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.codigo").value("CORPO_INVALIDO"))
                    .andExpect(jsonPath("$.detail").value("Corpo da requisição ausente ou malformado."));
        }

        @Test
        void corpoAusente() throws Exception {
            mockMvc.perform(post("/fake/corpo").contentType(MediaType.APPLICATION_JSON))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.detail").value("Corpo da requisição ausente ou malformado."));
        }
    }

    @Nested
    class ParametrosDaRequisicao {

        @Test
        void parametrosValidosPassam() throws Exception {
            mockMvc.perform(get("/fake/parametros").param("data", "2027-12-10").param("status", "AGENDADO"))
                    .andExpect(status().isOk());
        }

        @Test
        void parametroObrigatorioAusente() throws Exception {
            mockMvc.perform(get("/fake/parametros"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.codigo").value("PARAMETRO_OBRIGATORIO"))
                    .andExpect(jsonPath("$.detail").value("O parâmetro 'data' é obrigatório."));
        }

        @Test
        void enumInvalidoNoParametroListaOsValoresAceitos() throws Exception {
            mockMvc.perform(get("/fake/parametros").param("data", "2027-12-10").param("status", "XPTO"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.codigo").value("PARAMETRO_INVALIDO"))
                    .andExpect(jsonPath("$.detail").value("Valor 'XPTO' inválido para o parâmetro 'status'. "
                            + "Valores aceitos: AGENDADO, CONFIRMADO, REALIZADO, CANCELADO."));
        }

        @Test
        void dataInvalidaNoParametroInformaOFormatoEsperado() throws Exception {
            mockMvc.perform(get("/fake/parametros").param("data", "10/12/2027"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.codigo").value("PARAMETRO_INVALIDO"))
                    .andExpect(jsonPath("$.detail")
                            .value("Valor '10/12/2027' inválido para o parâmetro 'data'. Formato esperado: yyyy-MM-dd."));
        }

        @Test
        void paginacaoForaDosLimitesListaOsErros() throws Exception {
            mockMvc.perform(get("/fake/parametros").param("data", "2027-12-10").param("page", "-1").param("size", "101"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.codigo").value("PARAMETRO_INVALIDO"))
                    .andExpect(jsonPath("$.detail").value("Um ou mais parâmetros são inválidos."))
                    .andExpect(jsonPath("$.erros", hasSize(2)))
                    .andExpect(jsonPath("$.erros[0].campo").value("page"))
                    .andExpect(jsonPath("$.erros[0].mensagem").value("A página deve ser maior ou igual a 0."))
                    .andExpect(jsonPath("$.erros[1].campo").value("size"))
                    .andExpect(jsonPath("$.erros[1].mensagem").value("O tamanho da página deve ser no máximo 100."));
        }

        @Test
        void constraintViolationExceptionListaOsErros() throws Exception {
            mockMvc.perform(get("/fake/violacao"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.codigo").value("PARAMETRO_INVALIDO"))
                    .andExpect(jsonPath("$.erros[0].campo").value("page"))
                    .andExpect(jsonPath("$.erros[0].mensagem").value("A página deve ser maior ou igual a 0."));
        }
    }

    @Nested
    class IntegridadeDoBanco {

        @Test
        void cpfDuplicadoPeloNomeDaConstraintDoHibernate() throws Exception {
            mockMvc.perform(get("/fake/integridade/uk_paciente_cpf"))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.codigo").value("CONFLITO"))
                    .andExpect(jsonPath("$.detail").value("Já existe paciente com este CPF."));
        }

        @Test
        void nomeDeSalaDuplicado() throws Exception {
            mockMvc.perform(get("/fake/integridade/uk_sala_nome"))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.detail").value("Já existe sala com este nome."));
        }

        @Test
        void sobreposicaoNaSalaPelaMensagemDoPostgres() throws Exception {
            mockMvc.perform(get("/fake/integridade-exclude/ex_agendamento_sala_sobreposicao"))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.detail").value("A sala já tem um exame nesse horário."));
        }

        @Test
        void sobreposicaoDoPacientePelaMensagemDoPostgres() throws Exception {
            mockMvc.perform(get("/fake/integridade-exclude/ex_agendamento_paciente_sobreposicao"))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.detail").value("O paciente já tem um exame nesse horário."));
        }

        @Test
        void constraintDesconhecidaTemMensagemGenerica() throws Exception {
            mockMvc.perform(get("/fake/integridade/fk_qualquer"))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.detail").value("A operação conflita com dados existentes."));
        }
    }

    @Nested
    class ErrosDeRotaEInesperados {

        @Test
        void rotaInexistenteVira404() throws Exception {
            mockMvc.perform(get("/nao-existe"))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.codigo").value("ROTA_NAO_ENCONTRADA"))
                    .andExpect(jsonPath("$.detail").value("A rota GET /nao-existe não existe."));
        }

        @Test
        void metodoNaoSuportadoVira405ComOsMetodosAceitos() throws Exception {
            mockMvc.perform(post("/fake/regra"))
                    .andExpect(status().isMethodNotAllowed())
                    .andExpect(header().string("Allow", "GET"))
                    .andExpect(jsonPath("$.codigo").value("METODO_NAO_PERMITIDO"))
                    .andExpect(jsonPath("$.detail")
                            .value("O método POST não é suportado nesta rota. Métodos aceitos: GET."));
        }

        @Test
        void erroInesperadoVira500SemVazarDetalhes() throws Exception {
            mockMvc.perform(get("/fake/inesperado"))
                    .andExpect(status().isInternalServerError())
                    .andExpect(jsonPath("$.codigo").value("ERRO_INTERNO"))
                    .andExpect(jsonPath("$.detail").value("Erro inesperado. Tente novamente mais tarde."))
                    .andExpect(content().string(not(containsString("segredo interno"))))
                    .andExpect(content().string(not(containsString("IllegalStateException"))));
        }

        @Test
        void excecaoDoSpringSemTraducaoTambemRecebeCodigoETimestamp() throws Exception {
            mockMvc.perform(post("/fake/corpo").contentType(MediaType.TEXT_PLAIN).content("x"))
                    .andExpect(status().isUnsupportedMediaType())
                    .andExpect(jsonPath("$.codigo").value("REQUISICAO_INVALIDA"))
                    .andExpect(jsonPath("$.timestamp").value("2027-01-15T12:00:00-03:00"));
        }
    }

    @Nested
    class FormatoDasDatas {

        @Test
        void dataHoraSaiComSegundosESemFracao() throws Exception {
            mockMvc.perform(get("/fake/datas"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.inicio").value("2027-12-10T08:00:00"))
                    .andExpect(jsonPath("$.dataNascimento").value("1990-05-05"));
        }
    }

    // ---------------------------------------------------------------------------------------------

    /**
     * @TestComponent: a varredura de componentes ignora esta classe, então ela só existe onde é importada
     * (@Import acima). Sem isto, ela vazaria para os testes de integração: o Spring Boot só ignora sozinho
     * classes aninhadas em classes com métodos @Test diretos, e aqui todos os testes estão em classes @Nested.
     */
    @TestComponent
    @RestController
    @RequestMapping("/fake")
    static class FakeController {

        record FakeRequest(
                @NotBlank(message = "O nome é obrigatório.")
                @Size(min = 3, message = "O nome deve ter ao menos 3 caracteres.")
                String nome,
                @NotNull(message = "A data de nascimento é obrigatória.") LocalDate dataNascimento,
                StatusAgendamento status,
                LocalDateTime inicio,
                Long pacienteId) {
        }

        record FakeDatas(LocalDateTime inicio, LocalDate dataNascimento) {
        }

        record FakeFiltro(@Min(value = 0, message = "A página deve ser maior ou igual a 0.") int page) {
        }

        private final Validator validator;

        FakeController(Validator validator) {
            this.validator = validator;
        }

        @GetMapping("/nao-encontrado")
        public void naoEncontrado() {
            throw RecursoNaoEncontradoException.paciente(99L);
        }

        @GetMapping("/conflito")
        public void conflito() {
            throw new ConflitoException("CPF_DUPLICADO", "Já existe paciente com este CPF.");
        }

        @GetMapping("/regra")
        public void regra() {
            throw new RegraNegocioException("SALA_INATIVA", "A Sala RX 2 está inativa.");
        }

        @PostMapping("/corpo")
        public FakeRequest corpo(@Valid @RequestBody FakeRequest request) {
            return request;
        }

        @GetMapping("/parametros")
        public String parametros(
                @RequestParam LocalDate data,
                @RequestParam(required = false) StatusAgendamento status,
                @RequestParam(defaultValue = "0") @Min(value = 0, message = "A página deve ser maior ou igual a 0.") int page,
                @RequestParam(defaultValue = "20") @Min(value = 1, message = "O tamanho da página deve ser no mínimo 1.")
                @Max(value = 100, message = "O tamanho da página deve ser no máximo 100.") int size) {
            return "ok";
        }

        @GetMapping("/violacao")
        public void violacao() {
            throw new ConstraintViolationException(validator.validate(new FakeFiltro(-1)));
        }

        /** Simula o que o Hibernate entrega para UNIQUE/CHECK/FK: o nome da constraint já extraído. */
        @GetMapping("/integridade/{constraint}")
        public void integridade(@PathVariable String constraint) {
            throw new DataIntegrityViolationException("could not execute statement",
                    new org.hibernate.exception.ConstraintViolationException("violação", new SQLException("erro"), constraint));
        }

        /** Simula uma violação de EXCLUDE: o Hibernate não extrai o nome, só a mensagem do PostgreSQL o traz. */
        @GetMapping("/integridade-exclude/{constraint}")
        public void integridadeExclude(@PathVariable String constraint) {
            throw new DataIntegrityViolationException("could not execute statement", new SQLException(
                    "ERROR: conflicting key value violates exclusion constraint \"" + constraint + "\"", "23P01"));
        }

        @GetMapping("/inesperado")
        public void inesperado() {
            throw new IllegalStateException("segredo interno");
        }

        @GetMapping("/datas")
        public FakeDatas datas() {
            return new FakeDatas(LocalDateTime.of(2027, 12, 10, 8, 0, 0, 123_456_789), LocalDate.of(1990, 5, 5));
        }
    }
}
