package br.com.agendaexames.dto;

import java.time.LocalDateTime;

import jakarta.validation.constraints.NotNull;

/**
 * O cliente informa só o início; o fim é calculado pelo servidor (não existe neste request).
 * Não usamos @Future: "não agendar no passado" é regra de negócio (422), validada no service com o Clock.
 */
public record AgendamentoRequest(

        @NotNull(message = "O paciente é obrigatório.")
        Long pacienteId,

        @NotNull(message = "A sala é obrigatória.")
        Long salaId,

        @NotNull(message = "O tipo de exame é obrigatório.")
        Long tipoExameId,

        @NotNull(message = "O início é obrigatório.")
        LocalDateTime inicio) {
}
