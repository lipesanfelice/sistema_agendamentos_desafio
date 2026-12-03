package br.com.agendaexames.controller;

import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;

import br.com.agendaexames.dto.TipoExameRequest;
import br.com.agendaexames.dto.TipoExameResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

/**
 * Contrato HTTP das rotas de tipos de exame: documentação OpenAPI e validação de entrada (@Valid).
 * O controller implementa esta interface e fica só com o mapeamento das rotas e a chamada ao service.
 *
 * Por que a validação fica aqui e não no controller: pela especificação do Bean Validation, um método que
 * implementa outro não pode acrescentar restrições nem @Valid aos parâmetros (o Hibernate Validator recusa
 * com o erro HV000151). O Spring MVC enxerga as anotações da interface e valida normalmente.
 */
@Tag(name = "Tipos de exame")
public interface TipoExameApi {

    @Operation(operationId = "cadastrarTipoExame", summary = "Cadastra um tipo de exame",
            description = "A duração, em minutos e maior que zero, define o fim dos agendamentos desse tipo.")
    @ApiResponse(responseCode = "201", description = "Tipo de exame cadastrado. O header Location aponta para /tipos-exame/{id}.",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = TipoExameResponse.class)))
    @ApiResponse(responseCode = "400", description = "Nome ausente ou duração ausente/menor ou igual a zero "
            + "(código VALIDACAO, com a lista \"erros\").",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class),
            examples = {
                    @ExampleObject(name = "Duração inválida", value = ExemplosDeErro.TIPO_EXAME_VALIDACAO) }))
    ResponseEntity<TipoExameResponse> cadastrar(@Valid TipoExameRequest request);
}
