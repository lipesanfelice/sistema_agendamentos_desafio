package br.com.agendaexames.mapper;

import br.com.agendaexames.domain.Agendamento;
import br.com.agendaexames.domain.Paciente;
import br.com.agendaexames.domain.Sala;
import br.com.agendaexames.domain.TipoExame;
import br.com.agendaexames.dto.AgendamentoResponse;
import br.com.agendaexames.dto.AgendamentoResponse.PacienteResumoResponse;
import br.com.agendaexames.dto.AgendamentoResponse.SalaResumoResponse;
import br.com.agendaexames.dto.AgendamentoResponse.TipoExameResumoResponse;

/**
 * Acessa paciente, sala e tipo de exame (relações LAZY): deve ser chamado dentro da transação,
 * já que open-in-view está desligado.
 */
public final class AgendamentoMapper {

    private AgendamentoMapper() {
    }

    public static AgendamentoResponse toResponse(Agendamento agendamento) {
        Paciente paciente = agendamento.getPaciente();
        Sala sala = agendamento.getSala();
        TipoExame tipoExame = agendamento.getTipoExame();
        return new AgendamentoResponse(
                agendamento.getId(),
                new PacienteResumoResponse(paciente.getId(), paciente.getNome()),
                new SalaResumoResponse(sala.getId(), sala.getNome()),
                new TipoExameResumoResponse(tipoExame.getId(), tipoExame.getNome(), tipoExame.getDuracaoMinutos()),
                agendamento.getInicio(),
                agendamento.getFim(),
                agendamento.getStatus(),
                agendamento.getMotivoCancelamento());
    }
}
