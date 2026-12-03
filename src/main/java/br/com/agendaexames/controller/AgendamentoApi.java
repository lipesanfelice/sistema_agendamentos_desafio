package br.com.agendaexames.controller;

import java.time.LocalDate;

import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;

import br.com.agendaexames.domain.StatusAgendamento;
import br.com.agendaexames.dto.AgendamentoRequest;
import br.com.agendaexames.dto.AgendamentoResponse;
import br.com.agendaexames.dto.AlterarStatusRequest;
import br.com.agendaexames.dto.PaginaResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

/**
 * Contrato HTTP das rotas de agendamentos: documentação OpenAPI e validação de entrada (@Valid nos corpos; @Min/@Max em page e size).
 * O controller implementa esta interface e fica só com o mapeamento das rotas e a chamada ao service.
 *
 * Por que a validação fica aqui e não no controller: pela especificação do Bean Validation, um método que
 * implementa outro não pode acrescentar restrições nem @Valid aos parâmetros (o Hibernate Validator recusa
 * com o erro HV000151). O Spring MVC enxerga as anotações da interface e valida normalmente.
 */
@Tag(name = "Agendamentos")
public interface AgendamentoApi {

    @Operation(operationId = "criarAgendamento", summary = "Cria um agendamento",
            description = "O fim é calculado pelo servidor (início + duração do tipo de exame) e todo agendamento nasce "
                    + "AGENDADO. Validações, nesta ordem: paciente, sala e tipo existem (404); sala ativa (422); início "
                    + "não está no passado (422); sem sobreposição na sala (409); sem sobreposição do paciente em "
                    + "qualquer sala (409). Um exame que termina às 09:15 não conflita com outro que começa às 09:15, "
                    + "e agendamentos cancelados não contam.")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = AgendamentoRequest.class), examples = {
                    @ExampleObject(name = "Cenário 1 - horário de um agendamento cancelado", value = """
                            { "pacienteId": 3, "salaId": 1, "tipoExameId": 1, "inicio": "2027-12-10T08:30:00" }"""),
                    @ExampleObject(name = "Cenário 2 - conflito de horário na mesma sala", value = """
                            { "pacienteId": 4, "salaId": 1, "tipoExameId": 1, "inicio": "2027-12-10T08:10:00" }"""),
                    @ExampleObject(name = "Cenário 3 - paciente em duas salas ao mesmo tempo", value = """
                            { "pacienteId": 3, "salaId": 3, "tipoExameId": 3, "inicio": "2027-12-10T09:20:00" }"""),
                    @ExampleObject(name = "Cenário 4 - sala inativa", value = """
                            { "pacienteId": 1, "salaId": 4, "tipoExameId": 1, "inicio": "2027-12-10T10:00:00" }"""),
                    @ExampleObject(name = "Cenário 5 - no passado", value = """
                            { "pacienteId": 1, "salaId": 1, "tipoExameId": 1, "inicio": "2025-01-10T08:00:00" }""") }))
    @ApiResponse(responseCode = "201", description = "Agendamento criado. O header Location aponta para /agendamentos/{id}.",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = AgendamentoResponse.class)))
    @ApiResponse(responseCode = "400", description = "Campo ausente ou em formato inválido (códigos VALIDACAO ou CORPO_INVALIDO).",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class),
            examples = {
                    @ExampleObject(name = "Campo obrigatório ausente", value = ExemplosDeErro.AGENDAMENTO_VALIDACAO),
                    @ExampleObject(name = "Início em formato inválido", value = ExemplosDeErro.AGENDAMENTO_INICIO_INVALIDO) }))
    @ApiResponse(responseCode = "404", description = "Paciente, sala ou tipo de exame não encontrado "
            + "(PACIENTE_NAO_ENCONTRADO, SALA_NAO_ENCONTRADA ou TIPO_EXAME_NAO_ENCONTRADO).",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class),
            examples = {
                    @ExampleObject(name = "Paciente inexistente", value = ExemplosDeErro.AGENDAMENTO_PACIENTE_NAO_ENCONTRADO),
                    @ExampleObject(name = "Sala inexistente", value = ExemplosDeErro.AGENDAMENTO_SALA_NAO_ENCONTRADA),
                    @ExampleObject(name = "Tipo de exame inexistente", value = ExemplosDeErro.AGENDAMENTO_TIPO_EXAME_NAO_ENCONTRADO) }))
    @ApiResponse(responseCode = "409", description = "Sobreposição de horário na sala (CONFLITO_SALA) ou do paciente "
            + "(CONFLITO_PACIENTE); em requisições simultâneas, CONFLITO.",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class),
            examples = {
                    @ExampleObject(name = "Conflito na sala", value = ExemplosDeErro.AGENDAMENTO_CONFLITO_SALA),
                    @ExampleObject(name = "Conflito do paciente", value = ExemplosDeErro.AGENDAMENTO_CONFLITO_PACIENTE),
                    @ExampleObject(name = "Requisições simultâneas", value = ExemplosDeErro.AGENDAMENTO_CONFLITO_SIMULTANEO) }))
    @ApiResponse(responseCode = "422", description = "Sala inativa (SALA_INATIVA) ou início no passado (AGENDAMENTO_NO_PASSADO).",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class),
            examples = {
                    @ExampleObject(name = "Sala inativa", value = ExemplosDeErro.AGENDAMENTO_SALA_INATIVA),
                    @ExampleObject(name = "Início no passado", value = ExemplosDeErro.AGENDAMENTO_NO_PASSADO) }))
    ResponseEntity<AgendamentoResponse> criar(@Valid AgendamentoRequest request);

    @Operation(operationId = "alterarStatusAgendamento", summary = "Muda o status de um agendamento",
            description = "Transições permitidas: AGENDADO -> CONFIRMADO ou CANCELADO; CONFIRMADO -> REALIZADO ou "
                    + "CANCELADO. REALIZADO e CANCELADO são finais. Qualquer outra transição (inclusive para o mesmo "
                    + "status) é recusada. O cancelamento exige motivoCancelamento, que é recusado nas demais transições. "
                    + "Cancelar libera o horário para novos agendamentos. Responde com o agendamento completo.")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = AlterarStatusRequest.class), examples = {
                    @ExampleObject(name = "Cenário 9 - confirmar (use id 1)", value = "{ \"status\": \"CONFIRMADO\" }"),
                    @ExampleObject(name = "Cenário 10 - transição inválida (use id 4)", value = "{ \"status\": \"CONFIRMADO\" }"),
                    @ExampleObject(name = "Cenário 11 - cancelar sem motivo (use id 3)", value = "{ \"status\": \"CANCELADO\" }"),
                    @ExampleObject(name = "Cancelar com motivo", value = """
                            { "status": "CANCELADO", "motivoCancelamento": "Paciente pediu para remarcar" }""") }))
    @ApiResponse(responseCode = "200", description = "Status alterado.",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = AgendamentoResponse.class)))
    @ApiResponse(responseCode = "400", description = "Status ausente ou inexistente (a mensagem lista os valores aceitos).",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class),
            examples = {
                    @ExampleObject(name = "Status inexistente", value = ExemplosDeErro.STATUS_INEXISTENTE) }))
    @ApiResponse(responseCode = "404", description = "Agendamento não encontrado (código AGENDAMENTO_NAO_ENCONTRADO).",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class),
            examples = {
                    @ExampleObject(name = "Agendamento inexistente", value = ExemplosDeErro.STATUS_AGENDAMENTO_NAO_ENCONTRADO) }))
    @ApiResponse(responseCode = "422", description = "Status final (STATUS_FINAL), transição inválida (TRANSICAO_INVALIDA), "
            + "cancelamento sem motivo (MOTIVO_OBRIGATORIO) ou motivo fora do cancelamento (MOTIVO_NAO_PERMITIDO).",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class),
            examples = {
                    @ExampleObject(name = "Status final", value = ExemplosDeErro.STATUS_FINAL),
                    @ExampleObject(name = "Transição inválida", value = ExemplosDeErro.STATUS_TRANSICAO_INVALIDA),
                    @ExampleObject(name = "Cancelamento sem motivo", value = ExemplosDeErro.STATUS_MOTIVO_OBRIGATORIO),
                    @ExampleObject(name = "Motivo fora do cancelamento", value = ExemplosDeErro.STATUS_MOTIVO_NAO_PERMITIDO) }))
    AgendamentoResponse alterarStatus(@Parameter(description = "Id do agendamento.", example = "1") Long id,
            @Valid AlterarStatusRequest request);

    @Operation(operationId = "listarAgendaDoDia", summary = "Agenda do dia",
            description = "Agendamentos de um dia, ordenados pelo horário de início (e pelo id, no empate), com filtros "
                    + "opcionais por sala e por status. Sem filtro de status, todos aparecem, inclusive os cancelados. "
                    + "Uma sala inexistente no filtro resulta em página vazia.")
    @ApiResponse(responseCode = "200", description = "Página da agenda.")
    @ApiResponse(responseCode = "400", description = "data ausente ou fora do formato yyyy-MM-dd, status inexistente, "
            + "page negativa ou size fora de 1 a 100 (códigos PARAMETRO_OBRIGATORIO ou PARAMETRO_INVALIDO).",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class),
            examples = {
                    @ExampleObject(name = "Data ausente", value = ExemplosDeErro.AGENDA_DATA_AUSENTE),
                    @ExampleObject(name = "Paginação fora dos limites", value = ExemplosDeErro.AGENDA_PAGINACAO_INVALIDA) }))
    PaginaResponse<AgendamentoResponse> listarAgendaDoDia(
            @Parameter(description = "Dia da agenda, no formato yyyy-MM-dd. Obrigatório.", example = "2027-12-10")
            LocalDate data,
            @Parameter(description = "Filtra pela sala (opcional).", example = "1")
            Long salaId,
            @Parameter(description = "Filtra pelo status (opcional). Sem ele, todos os status aparecem.")
            StatusAgendamento status,
            @Parameter(description = "Número da página, começando em 0.")
            @Min(value = 0, message = "A página deve ser maior ou igual a 0.") int page,
            @Parameter(description = "Tamanho da página, de 1 a 100.")
            @Min(value = 1, message = "O tamanho da página deve ser no mínimo 1.")
            @Max(value = 100, message = "O tamanho da página deve ser no máximo 100.") int size);
}
