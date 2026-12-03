package br.com.agendaexames.controller;

import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;

import br.com.agendaexames.dto.PacienteRequest;
import br.com.agendaexames.dto.PacienteResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

/**
 * Contrato HTTP das rotas de pacientes: documentação OpenAPI e validação de entrada (@Valid).
 * O controller implementa esta interface e fica só com o mapeamento das rotas e a chamada ao service.
 *
 * Por que a validação fica aqui e não no controller: pela especificação do Bean Validation, um método que
 * implementa outro não pode acrescentar restrições nem @Valid aos parâmetros (o Hibernate Validator recusa
 * com o erro HV000151). O Spring MVC enxerga as anotações da interface e valida normalmente.
 */
@Tag(name = "Pacientes")
public interface PacienteApi {

    @Operation(operationId = "cadastrarPaciente", summary = "Cadastra um paciente",
            description = "Nome, CPF e data de nascimento são obrigatórios; telefone e e-mail são opcionais. "
                    + "O CPF pode vir com ou sem máscara, é validado pelos dígitos verificadores e gravado só com os números.")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = PacienteRequest.class), examples = {
                    @ExampleObject(name = "Cenário 8 - paciente válido", value = """
                            { "nome": "Elisa Martins Costa", "cpf": "905.127.386-02", "dataNascimento": "1990-05-05",
                              "telefone": "(11) 90000-0005" }"""),
                    @ExampleObject(name = "Cenário 6 - CPF inválido", value = """
                            { "nome": "Elisa Martins Costa", "cpf": "529.982.247-26", "dataNascimento": "1990-05-05" }"""),
                    @ExampleObject(name = "Cenário 7 - CPF já existente (com máscara)", value = """
                            { "nome": "Elisa Martins Costa", "cpf": "168.995.350-09", "dataNascimento": "1990-05-05" }""") }))
    @ApiResponse(responseCode = "201", description = "Paciente cadastrado. O header Location aponta para /pacientes/{id}.",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = PacienteResponse.class)))
    @ApiResponse(responseCode = "400", description = "Campo inválido: obrigatório ausente, CPF inválido, data de "
            + "nascimento no futuro, e-mail malformado (código VALIDACAO, com a lista \"erros\").",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class),
            examples = {
                    @ExampleObject(name = "CPF inválido", value = ExemplosDeErro.PACIENTE_VALIDACAO) }))
    @ApiResponse(responseCode = "409", description = "Já existe paciente com este CPF (código CPF_DUPLICADO).",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class),
            examples = {
                    @ExampleObject(name = "CPF já cadastrado", value = ExemplosDeErro.PACIENTE_CPF_DUPLICADO) }))
    ResponseEntity<PacienteResponse> cadastrar(@Valid PacienteRequest request);

    @Operation(operationId = "buscarPaciente", summary = "Busca um paciente pelo id")
    @ApiResponse(responseCode = "200", description = "Paciente encontrado.",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = PacienteResponse.class)))
    @ApiResponse(responseCode = "400", description = "Id não numérico (código PARAMETRO_INVALIDO).",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class),
            examples = {
                    @ExampleObject(name = "Id não numérico", value = ExemplosDeErro.PACIENTE_ID_INVALIDO) }))
    @ApiResponse(responseCode = "404", description = "Paciente não encontrado (código PACIENTE_NAO_ENCONTRADO).",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class),
            examples = {
                    @ExampleObject(name = "Paciente inexistente", value = ExemplosDeErro.PACIENTE_NAO_ENCONTRADO) }))
    PacienteResponse buscarPorId(@Parameter(description = "Id do paciente.", example = "1") Long id);
}
