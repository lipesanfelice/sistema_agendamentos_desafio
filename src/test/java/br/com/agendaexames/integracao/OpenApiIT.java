package br.com.agendaexames.integracao;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;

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

    @Test
    void swaggerUiEstaDisponivel() throws Exception {
        mockMvc.perform(get("/swagger-ui.html"))
                .andExpect(status().is3xxRedirection());
        mockMvc.perform(get("/swagger-ui/index.html"))
                .andExpect(status().isOk());
    }
}
