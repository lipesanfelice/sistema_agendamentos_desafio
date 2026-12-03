package br.com.agendaexames.integracao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

/** A documentação OpenAPI é gerada e descreve exatamente as rotas de negócio do enunciado. */
class OpenApiIT extends IntegracaoBaseIT {

    @Test
    void documentaAsRotasDoEnunciado() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("Mini agenda de exames"))
                .andExpect(jsonPath("$.info.version").value("1.0.0"))
                .andExpect(jsonPath("$.paths.keys()").value(Matchers.containsInAnyOrder(
                        "/pacientes", "/pacientes/{id}", "/salas", "/tipos-exame",
                        "/agendamentos", "/agendamentos/{id}/status")))
                .andExpect(jsonPath("$.paths['/pacientes'].post").exists())
                .andExpect(jsonPath("$.paths['/pacientes/{id}'].get").exists())
                .andExpect(jsonPath("$.paths['/salas'].post").exists())
                .andExpect(jsonPath("$.paths['/tipos-exame'].post").exists())
                .andExpect(jsonPath("$.paths['/agendamentos'].post").exists())
                .andExpect(jsonPath("$.paths['/agendamentos'].get").exists())
                .andExpect(jsonPath("$.paths['/agendamentos/{id}/status'].patch").exists());
    }

    @Test
    void documentaOFormatoRealDosErros() throws Exception {
        // As propriedades extras saem no nível de cima do JSON, e não num objeto "properties" aninhado.
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(jsonPath("$.components.schemas.ProblemDetail.properties.keys()").value(Matchers.contains(
                        "type", "title", "status", "detail", "instance", "codigo", "timestamp", "erros")));
    }

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void cadaExemploDeErroTemOStatusDaRespostaEmQueAparece() throws Exception {
        // Evita o exemplo de uma resposta 400 mostrar um corpo de 422, por exemplo.
        JsonNode paths = objectMapper.readTree(mockMvc.perform(get("/v3/api-docs"))
                .andReturn().getResponse().getContentAsString()).path("paths");
        int conferidos = 0;
        for (JsonNode rota : paths) {
            for (JsonNode operacao : rota) {
                var respostas = operacao.path("responses").fields();
                while (respostas.hasNext()) {
                    var resposta = respostas.next();
                    if (!resposta.getKey().startsWith("4")) {
                        continue;
                    }
                    JsonNode exemplos = resposta.getValue().path("content").path("application/problem+json").path("examples");
                    assertThat(exemplos.size()).as("exemplos da resposta %s de %s", resposta.getKey(), operacao.path("operationId"))
                            .isPositive();
                    for (JsonNode exemplo : exemplos) {
                        assertThat(exemplo.path("value").path("status").asText())
                                .as("%s em %s", exemplo.path("description").asText(), operacao.path("operationId").asText())
                                .isEqualTo(resposta.getKey());
                        conferidos++;
                    }
                }
            }
        }
        assertThat(conferidos).isEqualTo(25);
    }

    @Test
    void swaggerUiCarregaOTemaComModoClaroEEscuro() throws Exception {
        mockMvc.perform(get("/swagger-ui/index.html"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("../swagger-tema/tema.css")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("../swagger-tema/tema.js")));
        mockMvc.perform(get("/swagger-tema/tema.css"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("html.tema-escuro")));
        mockMvc.perform(get("/swagger-tema/tema.js")).andExpect(status().isOk());
    }

    @Test
    void swaggerUiEstaDisponivel() throws Exception {
        mockMvc.perform(get("/swagger-ui.html"))
                .andExpect(status().is3xxRedirection());
        mockMvc.perform(get("/swagger-ui/index.html"))
                .andExpect(status().isOk());
    }
}
