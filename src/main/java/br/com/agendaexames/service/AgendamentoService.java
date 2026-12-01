package br.com.agendaexames.service;

import java.time.Clock;
import java.time.LocalDateTime;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.agendaexames.domain.Agendamento;
import br.com.agendaexames.domain.Paciente;
import br.com.agendaexames.domain.Sala;
import br.com.agendaexames.domain.TipoExame;
import br.com.agendaexames.dto.AgendamentoRequest;
import br.com.agendaexames.dto.AgendamentoResponse;
import br.com.agendaexames.exception.RegraNegocioException;
import br.com.agendaexames.mapper.AgendamentoMapper;
import br.com.agendaexames.repository.AgendamentoRepository;

@Service
public class AgendamentoService {

    private final AgendamentoRepository agendamentoRepository;
    private final PacienteService pacienteService;
    private final SalaService salaService;
    private final TipoExameService tipoExameService;
    private final Clock clock;

    public AgendamentoService(AgendamentoRepository agendamentoRepository, PacienteService pacienteService,
            SalaService salaService, TipoExameService tipoExameService, Clock clock) {
        this.agendamentoRepository = agendamentoRepository;
        this.pacienteService = pacienteService;
        this.salaService = salaService;
        this.tipoExameService = tipoExameService;
        this.clock = clock;
    }

    /**
     * Ordem das validações: existência (404) -> sala ativa (422) -> passado (422).
     */
    @Transactional
    public AgendamentoResponse criar(AgendamentoRequest request) {
        // 1. Paciente, sala e tipo de exame existem (cada buscarEntidade lança 404 com a mensagem específica).
        Paciente paciente = pacienteService.buscarEntidade(request.pacienteId());
        Sala sala = salaService.buscarEntidade(request.salaId());
        TipoExame tipoExame = tipoExameService.buscarEntidade(request.tipoExameId());

        // 2. Sala ativa.
        if (!sala.isAtiva()) {
            throw new RegraNegocioException("SALA_INATIVA", "A " + sala.getNome() + " está inativa.");
        }

        // Monta o agendamento em memória: trunca o início para minutos e calcula o fim.
        // Não grava nada; serve para as validações abaixo usarem exatamente os horários que serão gravados.
        Agendamento agendamento = Agendamento.agendar(paciente, sala, tipoExame, request.inicio());

        // 3. Não está no passado (início anterior ao "agora" do relógio da clínica).
        if (agendamento.getInicio().isBefore(LocalDateTime.now(clock))) {
            throw new RegraNegocioException("AGENDAMENTO_NO_PASSADO", "Não é permitido agendar no passado.");
        }

        // 4. Grava. O flush envia o INSERT agora: se houver sobreposição de horário, a EXCLUDE constraint do banco
        // dispara aqui e o handler devolve 409.
        Agendamento salvo = agendamentoRepository.saveAndFlush(agendamento);

        // 5. Converte dentro da transação: paciente, sala e tipo de exame são relações LAZY.
        return AgendamentoMapper.toResponse(salvo);
    }
}
