package br.com.agendaexames.controller;

import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;

import br.com.agendaexames.dto.SalaRequest;
import br.com.agendaexames.dto.SalaResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

/**
 * Contrato HTTP das rotas de salas: documentação OpenAPI e validação de entrada (@Valid).
 * O controller implementa esta interface e fica só com o mapeamento das rotas e a chamada ao service.
 *
 * Por que a validação fica aqui e não no controller: pela especificação do Bean Validation, um método que
 * implementa outro não pode acrescentar restrições nem @Valid aos parâmetros (o Hibernate Validator recusa
 * com o erro HV000151). O Spring MVC enxerga as anotações da interface e valida normalmente.
 */
@Tag(name = "Salas")
public interface SalaApi {

    @Operation(operationId = "cadastrarSala", summary = "Cadastra uma sala",
            description = "O nome é único sem diferenciar maiúsculas/minúsculas e sem os espaços das pontas "
                    + "(\"sala rx 1\" conflita com \"Sala RX 1\"). \"ativa\" é opcional e vale true se omitida.")
    @ApiResponse(responseCode = "201", description = "Sala cadastrada. O header Location aponta para /salas/{id}.",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = SalaResponse.class)))
    @ApiResponse(responseCode = "400", description = "Nome ausente ou longo demais (código VALIDACAO, com a lista \"erros\").",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class),
            examples = {
                    @ExampleObject(name = "Nome em branco", value = ExemplosDeErro.SALA_VALIDACAO) }))
    @ApiResponse(responseCode = "409", description = "Já existe sala com este nome (código SALA_DUPLICADA).",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class),
            examples = {
                    @ExampleObject(name = "Nome já cadastrado", value = ExemplosDeErro.SALA_DUPLICADA) }))
    ResponseEntity<SalaResponse> cadastrar(@Valid SalaRequest request);
}
