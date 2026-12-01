package br.com.agendaexames.dto;

import br.com.agendaexames.domain.StatusAgendamento;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** motivoCancelamento só é aceito (e é obrigatório) quando o novo status é CANCELADO; a regra está na entidade. */
public record AlterarStatusRequest(

        @NotNull(message = "O status é obrigatório.")
        StatusAgendamento status,

        @Size(max = 500, message = "O motivo do cancelamento deve ter no máximo 500 caracteres.")
        String motivoCancelamento) {
}
