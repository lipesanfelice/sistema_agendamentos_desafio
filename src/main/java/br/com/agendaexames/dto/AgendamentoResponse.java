package br.com.agendaexames.dto;

import java.time.LocalDateTime;

import br.com.agendaexames.domain.StatusAgendamento;

/** Formato do enunciado: paciente, sala e tipo de exame vêm resumidos; motivoCancelamento sai null quando não há. */
public record AgendamentoResponse(
        Long id,
        PacienteResumoResponse paciente,
        SalaResumoResponse sala,
        TipoExameResumoResponse tipoExame,
        LocalDateTime inicio,
        LocalDateTime fim,
        StatusAgendamento status,
        String motivoCancelamento) {

    public record PacienteResumoResponse(Long id, String nome) {
    }

    public record SalaResumoResponse(Long id, String nome) {
    }

    public record TipoExameResumoResponse(Long id, String nome, Integer duracaoMinutos) {
    }
}
