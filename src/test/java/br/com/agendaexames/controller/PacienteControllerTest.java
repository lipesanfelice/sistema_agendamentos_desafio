package br.com.agendaexames.controller;

import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import br.com.agendaexames.config.ValidacaoConfig;
import br.com.agendaexames.dto.PacienteRequest;
import br.com.agendaexames.dto.PacienteResponse;
import br.com.agendaexames.exception.RecursoNaoEncontradoException;
import br.com.agendaexames.service.PacienteService;
import br.com.agendaexames.support.RelogioFixoConfig;

/** "Hoje", pelo RelogioFixoConfig, é 15/01/2027. */
@WebMvcTest(PacienteController.class)
@Import({ RelogioFixoConfig.class, ValidacaoConfig.class })
class PacienteControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PacienteService pacienteService;

    @Test
    void cadastrarDevolve201ComLocation() throws Exception {
        // Cenário 8.
        when(pacienteService.cadastrar(any(PacienteRequest.class))).thenReturn(new PacienteResponse(
                5L, "Elisa Martins Costa", "90512738602", LocalDate.of(1990, 5, 5), "(11) 90000-0005", null));

        cadastrar("""
                {"nome": "Elisa Martins Costa", "cpf": "905.127.386-02", "dataNascimento": "1990-05-05",
                 "telefone": "(11) 90000-0005"}""")
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/pacientes/5"))
                .andExpect(jsonPath("$.id").value(5))
                .andExpect(jsonPath("$.cpf").value("90512738602"))
                .andExpect(jsonPath("$.dataNascimento").value("1990-05-05"))
                .andExpect(jsonPath("$.telefone").value("(11) 90000-0005"))
                // O campo opcional sai como null, e não omitido.
                .andExpect(jsonPath("$", hasKey("email")))
                .andExpect(jsonPath("$.email").value(nullValue()));
    }

    @Test
    void cpfInvalidoDevolve400() throws Exception {
        // Cenário 6.
        cadastrar("""
                {"nome": "Elisa Martins Costa", "cpf": "529.982.247-26", "dataNascimento": "1990-05-05"}""")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("VALIDACAO"))
                .andExpect(jsonPath("$.erros", hasSize(1)))
                .andExpect(jsonPath("$.erros[0].campo").value("cpf"))
                .andExpect(jsonPath("$.erros[0].mensagem").value("CPF inválido."));
        verifyNoInteractions(pacienteService);
    }

    @Test
    void cpfEmBrancoTemUmaMensagemSo() throws Exception {
        cadastrar("""
                {"nome": "Elisa Martins Costa", "cpf": "", "dataNascimento": "1990-05-05"}""")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros[0].campo").value("cpf"))
                .andExpect(jsonPath("$.erros[0].mensagem").value("O CPF é obrigatório."));
    }

    @Test
    void nomeAusenteDevolve400() throws Exception {
        cadastrar("""
                {"cpf": "905.127.386-02", "dataNascimento": "1990-05-05"}""")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros[0].campo").value("nome"))
                .andExpect(jsonPath("$.erros[0].mensagem").value("O nome é obrigatório."));
    }

    @Test
    void dataDeNascimentoNoFuturoDevolve400() throws Exception {
        cadastrar("""
                {"nome": "Elisa Martins Costa", "cpf": "905.127.386-02", "dataNascimento": "2027-01-16"}""")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros[0].campo").value("dataNascimento"))
                .andExpect(jsonPath("$.erros[0].mensagem").value("A data de nascimento não pode estar no futuro."));
    }

    @Test
    void dataDeNascimentoHojeEAceitaPeloRelogioDaAplicacao() throws Exception {
        // 15/01/2027 é "hoje" no relógio fixo, mas está no futuro pelo relógio real da máquina.
        // Passar aqui prova que o @PastOrPresent usa o Clock da aplicação (ValidacaoConfig).
        when(pacienteService.cadastrar(any(PacienteRequest.class))).thenReturn(new PacienteResponse(
                6L, "Recém Nascido", "90512738602", LocalDate.of(2027, 1, 15), null, null));

        cadastrar("""
                {"nome": "Recém Nascido", "cpf": "905.127.386-02", "dataNascimento": "2027-01-15"}""")
                .andExpect(status().isCreated());
    }

    @Test
    void emailMalformadoDevolve400() throws Exception {
        cadastrar("""
                {"nome": "Elisa Martins Costa", "cpf": "905.127.386-02", "dataNascimento": "1990-05-05",
                 "email": "elisa@@exemplo"}""")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros[0].campo").value("email"))
                .andExpect(jsonPath("$.erros[0].mensagem").value("O e-mail é inválido."));
    }

    @Test
    void buscarDevolve200() throws Exception {
        when(pacienteService.buscarPorId(1L)).thenReturn(new PacienteResponse(
                1L, "Ana Paula Rocha", "52998224725", LocalDate.of(1988, 3, 14), "(11) 90000-0001",
                "ana.rocha@exemplo.com"));

        mockMvc.perform(get("/pacientes/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Ana Paula Rocha"));
    }

    @Test
    void buscarInexistenteDevolve404() throws Exception {
        when(pacienteService.buscarPorId(999L)).thenThrow(RecursoNaoEncontradoException.paciente(999L));

        mockMvc.perform(get("/pacientes/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codigo").value("PACIENTE_NAO_ENCONTRADO"))
                .andExpect(jsonPath("$.detail").value("Paciente 999 não encontrado."));
    }

    private ResultActions cadastrar(String json) throws Exception {
        return mockMvc.perform(post("/pacientes").contentType(MediaType.APPLICATION_JSON).content(json));
    }
}
