package br.com.agendaexames.dto;

import br.com.agendaexames.domain.StatusAgendamento;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** motivoCancelamento só é aceito (e é obrigatório) quando o novo status é CANCELADO; a regra está na entidade. */
@Schema(description = "Novo status do agendamento.")
public record AlterarStatusRequest(

        @Schema(description = "Novo status. Permitidos: AGENDADO -> CONFIRMADO ou CANCELADO; "
                + "CONFIRMADO -> REALIZADO ou CANCELADO. REALIZADO e CANCELADO são finais.", example = "CONFIRMADO")
        @NotNull(message = "O status é obrigatório.")
        StatusAgendamento status,

        @Schema(description = "Motivo do cancelamento: obrigatório SOMENTE quando status = CANCELADO, "
                + "e recusado nas demais transições.", nullable = true, maxLength = 500,
                example = "Paciente pediu para remarcar")
        @Size(max = 500, message = "O motivo do cancelamento deve ter no máximo 500 caracteres.")
        String motivoCancelamento) {
}
