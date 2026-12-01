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

import br.com.agendaexames.dto.TipoExameRequest;
import br.com.agendaexames.dto.TipoExameResponse;
import br.com.agendaexames.service.TipoExameService;
import br.com.agendaexames.support.RelogioFixoConfig;

/** Tipo de exame não tem regra de unicidade, então não há cenário de 409. */
@WebMvcTest(TipoExameController.class)
@Import(RelogioFixoConfig.class)
class TipoExameControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TipoExameService tipoExameService;

    @Test
    void cadastrarDevolve201ComLocation() throws Exception {
        when(tipoExameService.cadastrar(any(TipoExameRequest.class)))
                .thenReturn(new TipoExameResponse(4L, "Ressonância de joelho", 40));

        cadastrar("{\"nome\": \"Ressonância de joelho\", \"duracaoMinutos\": 40}")
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/tipos-exame/4"))
                .andExpect(jsonPath("$.id").value(4))
                .andExpect(jsonPath("$.duracaoMinutos").value(40));
    }

    @Test
    void duracaoZeroDevolve400() throws Exception {
        cadastrar("{\"nome\": \"Ressonância de joelho\", \"duracaoMinutos\": 0}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("VALIDACAO"))
                .andExpect(jsonPath("$.erros[0].campo").value("duracaoMinutos"))
                .andExpect(jsonPath("$.erros[0].mensagem").value("A duração deve ser maior que zero."));
        verifyNoInteractions(tipoExameService);
    }

    @Test
    void corpoVazioListaOsDoisCampos() throws Exception {
        cadastrar("{}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros[0].campo").value("duracaoMinutos"))
                .andExpect(jsonPath("$.erros[0].mensagem").value("A duração é obrigatória."))
                .andExpect(jsonPath("$.erros[1].campo").value("nome"))
                .andExpect(jsonPath("$.erros[1].mensagem").value("O nome é obrigatório."));
    }

    private ResultActions cadastrar(String json) throws Exception {
        return mockMvc.perform(post("/tipos-exame").contentType(MediaType.APPLICATION_JSON).content(json));
    }
}
