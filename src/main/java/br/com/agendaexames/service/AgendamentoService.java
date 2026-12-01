package br.com.agendaexames.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.agendaexames.domain.Agendamento;
import br.com.agendaexames.domain.Paciente;
import br.com.agendaexames.domain.Sala;
import br.com.agendaexames.domain.TipoExame;
import br.com.agendaexames.dto.AgendamentoRequest;
import br.com.agendaexames.dto.AgendamentoResponse;
import br.com.agendaexames.mapper.AgendamentoMapper;
import br.com.agendaexames.repository.AgendamentoRepository;

@Service
public class AgendamentoService {

    private final AgendamentoRepository agendamentoRepository;
    private final PacienteService pacienteService;
    private final SalaService salaService;
    private final TipoExameService tipoExameService;

    public AgendamentoService(AgendamentoRepository agendamentoRepository, PacienteService pacienteService,
            SalaService salaService, TipoExameService tipoExameService) {
        this.agendamentoRepository = agendamentoRepository;
        this.pacienteService = pacienteService;
        this.salaService = salaService;
        this.tipoExameService = tipoExameService;
    }

    @Transactional
    public AgendamentoResponse criar(AgendamentoRequest request) {
        // 1. Paciente, sala e tipo de exame existem (cada buscarEntidade lança 404 com a mensagem específica).
        Paciente paciente = pacienteService.buscarEntidade(request.pacienteId());
        Sala sala = salaService.buscarEntidade(request.salaId());
        TipoExame tipoExame = tipoExameService.buscarEntidade(request.tipoExameId());

        // Monta o agendamento em memória: trunca o início para minutos e calcula o fim.
        Agendamento agendamento = Agendamento.agendar(paciente, sala, tipoExame, request.inicio());

        // Grava. O flush envia o INSERT agora: se houver sobreposição de horário, a EXCLUDE constraint do banco
        // dispara aqui e o handler devolve 409.
        Agendamento salvo = agendamentoRepository.saveAndFlush(agendamento);

        // Converte dentro da transação: paciente, sala e tipo de exame são relações LAZY.
        return AgendamentoMapper.toResponse(salvo);
    }
}
