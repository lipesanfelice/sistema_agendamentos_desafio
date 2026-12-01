package br.com.agendaexames.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import br.com.agendaexames.domain.StatusAgendamento;
import br.com.agendaexames.dto.AgendamentoRequest;
import br.com.agendaexames.dto.AgendamentoResponse;
import br.com.agendaexames.dto.AgendamentoResponse.PacienteResumoResponse;
import br.com.agendaexames.dto.AgendamentoResponse.SalaResumoResponse;
import br.com.agendaexames.dto.AgendamentoResponse.TipoExameResumoResponse;
import br.com.agendaexames.service.AgendamentoService;
import br.com.agendaexames.support.RelogioFixoConfig;

@WebMvcTest(AgendamentoController.class)
@Import(RelogioFixoConfig.class)
class AgendamentoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AgendamentoService agendamentoService;

    @Test
    void criarDevolve201ComLocationECorpoNoFormatoDoEnunciado() throws Exception {
        when(agendamentoService.criar(any(AgendamentoRequest.class))).thenReturn(new AgendamentoResponse(5L,
                new PacienteResumoResponse(3L, "Carla Mendes Souza"),
                new SalaResumoResponse(1L, "Sala RX 1"),
                new TipoExameResumoResponse(1L, "Raio-X de tórax", 15),
                LocalDateTime.of(2027, 12, 10, 8, 30),
                LocalDateTime.of(2027, 12, 10, 8, 45),
                StatusAgendamento.AGENDADO,
                null));

        criar("""
                {"pacienteId": 3, "salaId": 1, "tipoExameId": 1, "inicio": "2027-12-10T08:30:00"}""")
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/agendamentos/5"))
                // Comparação estrita: nenhum campo a mais ou a menos, e motivoCancelamento presente como null.
                .andExpect(content().json("""
                        {
                          "id": 5,
                          "paciente": { "id": 3, "nome": "Carla Mendes Souza" },
                          "sala": { "id": 1, "nome": "Sala RX 1" },
                          "tipoExame": { "id": 1, "nome": "Raio-X de tórax", "duracaoMinutos": 15 },
                          "inicio": "2027-12-10T08:30:00",
                          "fim": "2027-12-10T08:45:00",
                          "status": "AGENDADO",
                          "motivoCancelamento": null
                        }""", JsonCompareMode.STRICT));
    }

    @Test
    void semPacienteIdDevolve400() throws Exception {
        criar("""
                {"salaId": 1, "tipoExameId": 1, "inicio": "2027-12-10T08:30:00"}""")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("VALIDACAO"))
                .andExpect(jsonPath("$.erros[0].campo").value("pacienteId"))
                .andExpect(jsonPath("$.erros[0].mensagem").value("O paciente é obrigatório."));
        verifyNoInteractions(agendamentoService);
    }

    @Test
    void semInicioDevolve400() throws Exception {
        criar("""
                {"pacienteId": 3, "salaId": 1, "tipoExameId": 1}""")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros[0].campo").value("inicio"))
                .andExpect(jsonPath("$.erros[0].mensagem").value("O início é obrigatório."));
        verifyNoInteractions(agendamentoService);
    }

    @Test
    void inicioEmFormatoInvalidoDevolve400() throws Exception {
        criar("""
                {"pacienteId": 3, "salaId": 1, "tipoExameId": 1, "inicio": "10/12/2027 08:30"}""")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("CORPO_INVALIDO"))
                .andExpect(jsonPath("$.detail").value(
                        "Valor '10/12/2027 08:30' inválido para inicio. Formato esperado: yyyy-MM-dd'T'HH:mm:ss."));
        verifyNoInteractions(agendamentoService);
    }

    private ResultActions criar(String json) throws Exception {
        return mockMvc.perform(post("/agendamentos").contentType(MediaType.APPLICATION_JSON).content(json));
    }
}
