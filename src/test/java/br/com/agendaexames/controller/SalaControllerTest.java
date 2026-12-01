package br.com.agendaexames.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import br.com.agendaexames.dto.SalaRequest;
import br.com.agendaexames.dto.SalaResponse;
import br.com.agendaexames.exception.ConflitoException;
import br.com.agendaexames.service.SalaService;
import br.com.agendaexames.support.RelogioFixoConfig;

@WebMvcTest(SalaController.class)
@Import(RelogioFixoConfig.class)
class SalaControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private SalaService salaService;

    @Test
    void cadastrarDevolve201ComLocation() throws Exception {
        when(salaService.cadastrar(any(SalaRequest.class))).thenReturn(new SalaResponse(5L, "Sala RM 1", true));

        cadastrar("{\"nome\": \"Sala RM 1\"}")
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/salas/5"))
                .andExpect(jsonPath("$.id").value(5))
                .andExpect(jsonPath("$.nome").value("Sala RM 1"))
                .andExpect(jsonPath("$.ativa").value(true));
    }

    @Test
    void nomeEmBrancoDevolve400() throws Exception {
        cadastrar("{\"nome\": \"  \"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros[0].campo").value("nome"))
                .andExpect(jsonPath("$.erros[0].mensagem").value("O nome é obrigatório."));
        verifyNoInteractions(salaService);
    }

    @Test
    void nomeDuplicadoDevolve409() throws Exception {
        when(salaService.cadastrar(any(SalaRequest.class)))
                .thenThrow(new ConflitoException("SALA_DUPLICADA", "Já existe sala com o nome 'Sala RX 1'."));

        cadastrar("{\"nome\": \"Sala RX 1\"}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("SALA_DUPLICADA"))
                .andExpect(jsonPath("$.detail").value("Já existe sala com o nome 'Sala RX 1'."));
    }

    private ResultActions cadastrar(String json) throws Exception {
        return mockMvc.perform(post("/salas").contentType(MediaType.APPLICATION_JSON).content(json));
    }
}
