package br.com.agendaexames.integracao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.ResultActions;

/**
 * Os 12 cenários do JSON de exemplo do enunciado, pela API HTTP e contra o PostgreSQL real.
 * Cada @DisplayName é o "nome" do cenário no enunciado; cada teste parte da massa inicial (ver IntegracaoBaseIT).
 */
class CenariosEnunciadoIT extends IntegracaoBaseIT {

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    @DisplayName("Agendar no horário de um agendamento cancelado")
    void cenario01() throws Exception {
        post("/agendamentos", """
                { "pacienteId": 3, "salaId": 1, "tipoExameId": 1, "inicio": "2027-12-10T08:30:00" }""")
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/agendamentos/5"))
                .andExpect(jsonPath("$.id").value(5))
                .andExpect(jsonPath("$.paciente.id").value(3))
                .andExpect(jsonPath("$.paciente.nome").value("Carla Mendes Souza"))
                .andExpect(jsonPath("$.sala.id").value(1))
                .andExpect(jsonPath("$.sala.nome").value("Sala RX 1"))
                .andExpect(jsonPath("$.tipoExame.id").value(1))
                .andExpect(jsonPath("$.tipoExame.nome").value("Raio-X de tórax"))
                .andExpect(jsonPath("$.tipoExame.duracaoMinutos").value(15))
                .andExpect(jsonPath("$.inicio").value("2027-12-10T08:30:00"))
                .andExpect(jsonPath("$.fim").value("2027-12-10T08:45:00"))
                .andExpect(jsonPath("$.status").value("AGENDADO"))
                .andExpect(jsonPath("$", hasKey("motivoCancelamento")))
                .andExpect(jsonPath("$.motivoCancelamento").value(nullValue()));
    }

    @Test
    @DisplayName("Conflito de horário na mesma sala")
    void cenario02() throws Exception {
        post("/agendamentos", """
                { "pacienteId": 4, "salaId": 1, "tipoExameId": 1, "inicio": "2027-12-10T08:10:00" }""")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("CONFLITO_SALA"))
                .andExpect(jsonPath("$.detail").value(containsString("Sala RX 1")))
                .andExpect(jsonPath("$.detail").value(containsString("08:00")))
                .andExpect(jsonPath("$.detail").value(containsString("08:15")));
        assertThat(totalDeAgendamentos()).isEqualTo(4);
    }

    @Test
    @DisplayName("Paciente com dois exames ao mesmo tempo em salas diferentes")
    void cenario03() throws Exception {
        post("/agendamentos", """
                { "pacienteId": 3, "salaId": 3, "tipoExameId": 3, "inicio": "2027-12-10T09:20:00" }""")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("CONFLITO_PACIENTE"))
                .andExpect(jsonPath("$.detail").value(containsString("09:00")))
                .andExpect(jsonPath("$.detail").value(containsString("09:30")))
                .andExpect(jsonPath("$.detail").value(containsString("Sala US 1")));
        assertThat(totalDeAgendamentos()).isEqualTo(4);
    }

    @Test
    @DisplayName("Agendar em sala inativa")
    void cenario04() throws Exception {
        post("/agendamentos", """
                { "pacienteId": 1, "salaId": 4, "tipoExameId": 1, "inicio": "2027-12-10T10:00:00" }""")
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.codigo").value("SALA_INATIVA"))
                .andExpect(jsonPath("$.detail").value("A Sala RX 2 está inativa."));
    }

    @Test
    @DisplayName("Agendar no passado")
    void cenario05() throws Exception {
        post("/agendamentos", """
                { "pacienteId": 1, "salaId": 1, "tipoExameId": 1, "inicio": "2025-01-10T08:00:00" }""")
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.codigo").value("AGENDAMENTO_NO_PASSADO"))
                .andExpect(jsonPath("$.detail").value("Não é permitido agendar no passado."));
    }

    @Test
    @DisplayName("Cadastrar paciente com CPF inválido")
    void cenario06() throws Exception {
        post("/pacientes", """
                { "nome": "Elisa Martins Costa", "cpf": "529.982.247-26", "dataNascimento": "1990-05-05" }""")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("VALIDACAO"))
                .andExpect(jsonPath("$.erros", hasSize(1)))
                .andExpect(jsonPath("$.erros[0].campo").value("cpf"))
                .andExpect(jsonPath("$.erros[0].mensagem").value("CPF inválido."));
        assertThat(totalDePacientes()).isEqualTo(4);
    }

    @Test
    @DisplayName("Cadastrar paciente com CPF já existente (com máscara)")
    void cenario07() throws Exception {
        post("/pacientes", """
                { "nome": "Elisa Martins Costa", "cpf": "168.995.350-09", "dataNascimento": "1990-05-05" }""")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("CPF_DUPLICADO"))
                .andExpect(jsonPath("$.detail").value("Já existe paciente com este CPF."));
        assertThat(totalDePacientes()).isEqualTo(4);
    }

    @Test
    @DisplayName("Cadastrar paciente válido")
    void cenario08() throws Exception {
        post("/pacientes", """
                { "nome": "Elisa Martins Costa", "cpf": "905.127.386-02", "dataNascimento": "1990-05-05",
                  "telefone": "(11) 90000-0005" }""")
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/pacientes/5"))
                .andExpect(content().json("""
                        { "id": 5, "nome": "Elisa Martins Costa", "cpf": "90512738602", "dataNascimento": "1990-05-05",
                          "telefone": "(11) 90000-0005", "email": null }""", JsonCompareMode.STRICT));

        // No banco, o CPF ficou só com os números.
        assertThat(jdbc.queryForObject("SELECT cpf FROM paciente WHERE id = 5", String.class)).isEqualTo("90512738602");
    }

    @Test
    @DisplayName("Confirmar um agendamento")
    void cenario09() throws Exception {
        patch("/agendamentos/1/status", """
                { "status": "CONFIRMADO" }""")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.status").value("CONFIRMADO"));

        // O dirty checking gravou de fato a mudança (não há save explícito no service).
        assertThat(statusNoBanco(1)).isEqualTo("CONFIRMADO");
    }

    @Test
    @DisplayName("Transição de status inválida")
    void cenario10() throws Exception {
        patch("/agendamentos/4/status", """
                { "status": "CONFIRMADO" }""")
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.codigo").value("STATUS_FINAL"))
                .andExpect(jsonPath("$.detail").value(containsString("CANCELADO é um status final")));
        assertThat(statusNoBanco(4)).isEqualTo("CANCELADO");
    }

    @Test
    @DisplayName("Cancelar sem motivo")
    void cenario11() throws Exception {
        patch("/agendamentos/3/status", """
                { "status": "CANCELADO" }""")
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.codigo").value("MOTIVO_OBRIGATORIO"))
                .andExpect(jsonPath("$.detail").value("O cancelamento exige um motivo."));
        assertThat(statusNoBanco(3)).isEqualTo("AGENDADO");
    }

    @Test
    @DisplayName("Agenda do dia na Sala RX 1")
    void cenario12() throws Exception {
        mockMvc.perform(get("/agendamentos?data=2027-12-10&salaId=1&page=0&size=20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.conteudo[*].id").value(org.hamcrest.Matchers.contains(1, 2, 4)))
                .andExpect(jsonPath("$.conteudo[2].status").value("CANCELADO"))
                .andExpect(jsonPath("$.conteudo[2].motivoCancelamento").value("Paciente pediu para remarcar"))
                // Corpo inteiro, exatamente como a resposta esperada do enunciado (sem campos a mais ou a menos).
                .andExpect(content().json("""
                        {
                          "conteudo": [
                            { "id": 1, "paciente": { "id": 1, "nome": "Ana Paula Rocha" },
                              "sala": { "id": 1, "nome": "Sala RX 1" },
                              "tipoExame": { "id": 1, "nome": "Raio-X de tórax", "duracaoMinutos": 15 },
                              "inicio": "2027-12-10T08:00:00", "fim": "2027-12-10T08:15:00",
                              "status": "AGENDADO", "motivoCancelamento": null },
                            { "id": 2, "paciente": { "id": 2, "nome": "Bruno Henrique Lima" },
                              "sala": { "id": 1, "nome": "Sala RX 1" },
                              "tipoExame": { "id": 1, "nome": "Raio-X de tórax", "duracaoMinutos": 15 },
                              "inicio": "2027-12-10T08:15:00", "fim": "2027-12-10T08:30:00",
                              "status": "CONFIRMADO", "motivoCancelamento": null },
                            { "id": 4, "paciente": { "id": 4, "nome": "Diego Fernandes Alves" },
                              "sala": { "id": 1, "nome": "Sala RX 1" },
                              "tipoExame": { "id": 1, "nome": "Raio-X de tórax", "duracaoMinutos": 15 },
                              "inicio": "2027-12-10T08:30:00", "fim": "2027-12-10T08:45:00",
                              "status": "CANCELADO", "motivoCancelamento": "Paciente pediu para remarcar" }
                          ],
                          "pagina": 0,
                          "tamanho": 20,
                          "totalElementos": 3,
                          "totalPaginas": 1
                        }""", JsonCompareMode.STRICT));
    }

    // ---------------------------------------------------------------------------------------------

    private ResultActions post(String rota, String json) throws Exception {
        return mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post(rota)
                .contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private ResultActions patch(String rota, String json) throws Exception {
        return mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch(rota)
                .contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private Integer totalDeAgendamentos() {
        return jdbc.queryForObject("SELECT count(*) FROM agendamento", Integer.class);
    }

    private Integer totalDePacientes() {
        return jdbc.queryForObject("SELECT count(*) FROM paciente", Integer.class);
    }

    private String statusNoBanco(long agendamentoId) {
        return jdbc.queryForObject("SELECT status FROM agendamento WHERE id = ?", String.class, agendamentoId);
    }
}
