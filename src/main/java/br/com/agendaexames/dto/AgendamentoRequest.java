package br.com.agendaexames.dto;

import java.time.LocalDateTime;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

/**
 * O cliente informa só o início; o fim é calculado pelo servidor (não existe neste request).
 * Não usamos @Future: "não agendar no passado" é regra de negócio (422), validada no service com o Clock.
 */
@Schema(description = "Dados para criar um agendamento. O fim NÃO é enviado: o servidor calcula "
        + "início + duração do tipo de exame. Todo agendamento nasce AGENDADO.")
public record AgendamentoRequest(

        @Schema(description = "Id do paciente.", example = "3")
        @NotNull(message = "O paciente é obrigatório.")
        Long pacienteId,

        @Schema(description = "Id da sala (precisa estar ativa).", example = "1")
        @NotNull(message = "A sala é obrigatória.")
        Long salaId,

        @Schema(description = "Id do tipo de exame (define a duração).", example = "1")
        @NotNull(message = "O tipo de exame é obrigatório.")
        Long tipoExameId,

        @Schema(description = "Data e hora de início, no horário da clínica (yyyy-MM-dd'T'HH:mm:ss). "
                + "Não pode estar no passado; segundos são descartados.", example = "2027-12-10T08:30:00")
        @NotNull(message = "O início é obrigatório.")
        LocalDateTime inicio) {
}
