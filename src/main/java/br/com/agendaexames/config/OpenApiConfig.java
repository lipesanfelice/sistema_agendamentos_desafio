package br.com.agendaexames.config;

import java.util.List;

import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.ArraySchema;
import io.swagger.v3.oas.models.media.DateTimeSchema;
import io.swagger.v3.oas.models.media.IntegerSchema;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.tags.Tag;

/** Metadados da documentação OpenAPI (Swagger UI em /swagger-ui.html, JSON em /v3/api-docs). */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI openApi() {
        return new OpenAPI().info(new Info()
                .title("Mini agenda de exames")
                .description("API REST de agenda de exames de uma clínica fictícia de diagnóstico por imagem: "
                        + "cadastro de pacientes, salas e tipos de exame, e agendamento sem conflitos de horário "
                        + "por sala e por paciente. Erros seguem o formato ProblemDetail (RFC 9457), com as "
                        + "propriedades extras \"codigo\", \"timestamp\" e, nas validações, \"erros\".")
                .version("1.0.0"))
                // Ordem das seções no Swagger: a ordem natural de uso (cadastros primeiro, agendamentos por último).
                .tags(List.of(
                        new Tag().name("Pacientes").description("Cadastro e busca de pacientes."),
                        new Tag().name("Salas").description("Cadastro de salas."),
                        new Tag().name("Tipos de exame").description("Cadastro de tipos de exame."),
                        new Tag().name("Agendamentos").description("Criação, mudança de status e agenda do dia.")));
    }

    /**
     * O schema gerado automaticamente para o ProblemDetail do Spring mostra um objeto aninhado "properties",
     * mas no JSON real as propriedades extras saem no nível de cima (é assim que o Spring serializa).
     * Aqui o schema é reescrito para descrever exatamente o que o GlobalExceptionHandler devolve.
     */
    @Bean
    public OpenApiCustomizer formatoDosErros() {
        return openApi -> {
            Schema<?> erroCampo = new ObjectSchema()
                    .addProperty("campo", new StringSchema().example("cpf"))
                    .addProperty("mensagem", new StringSchema().example("CPF inválido."));
            Schema<?> problemDetail = new ObjectSchema()
                    .description("Erro no formato ProblemDetail (RFC 9457) com as propriedades extras da API.")
                    .addProperty("type", new StringSchema().format("uri")
                            .example("https://agenda-exames/erros/sala_inativa"))
                    .addProperty("title", new StringSchema().example("Regra de negócio violada"))
                    .addProperty("status", new IntegerSchema().example(422))
                    .addProperty("detail", new StringSchema().example("A Sala RX 2 está inativa."))
                    .addProperty("instance", new StringSchema().format("uri").example("/agendamentos"))
                    .addProperty("codigo", new StringSchema()
                            .description("Identificador estável do erro, para quem consome a API decidir o que fazer.")
                            .example("SALA_INATIVA"))
                    .addProperty("timestamp", new DateTimeSchema().example("2026-12-01T10:00:00-03:00"))
                    .addProperty("erros", new ArraySchema().items(erroCampo)
                            .description("Só nos erros de validação (400): um item por campo ou parâmetro inválido."));
            openApi.getComponents().addSchemas("ProblemDetail", problemDetail);
        };
    }
}
