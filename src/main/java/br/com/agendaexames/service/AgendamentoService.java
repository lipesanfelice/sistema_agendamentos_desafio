package br.com.agendaexames.service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.agendaexames.domain.Agendamento;
import br.com.agendaexames.domain.Paciente;
import br.com.agendaexames.domain.Sala;
import br.com.agendaexames.domain.StatusAgendamento;
import br.com.agendaexames.domain.TipoExame;
import br.com.agendaexames.dto.AgendamentoRequest;
import br.com.agendaexames.dto.AgendamentoResponse;
import br.com.agendaexames.dto.AlterarStatusRequest;
import br.com.agendaexames.dto.PaginaResponse;
import br.com.agendaexames.exception.ConflitoException;
import br.com.agendaexames.exception.RecursoNaoEncontradoException;
import br.com.agendaexames.exception.RegraNegocioException;
import br.com.agendaexames.mapper.AgendamentoMapper;
import br.com.agendaexames.repository.AgendamentoRepository;
import br.com.agendaexames.repository.AgendamentoSpecs;

@Service
public class AgendamentoService {

    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm");

    /** Ordem fixa da agenda: horário de início e, no empate, id (para a paginação ser estável). */
    private static final Sort ORDEM_DA_AGENDA = Sort.by("inicio").ascending().and(Sort.by("id").ascending());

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
     * Ordem das validações: existência (404) -> sala ativa (422) -> passado (422) -> conflito na sala (409)
     * -> conflito do paciente (409). As baratas e que não dependem de outros agendamentos vêm primeiro.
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

        // 4. Sem sobreposição na mesma sala (cancelados não contam).
        List<Agendamento> conflitosNaSala = agendamentoRepository.buscarConflitosNaSala(
                sala.getId(), agendamento.getInicio(), agendamento.getFim(), StatusAgendamento.CANCELADO);
        if (!conflitosNaSala.isEmpty()) {
            Agendamento conflito = conflitosNaSala.get(0);
            throw new ConflitoException("CONFLITO_SALA", "A " + sala.getNome() + " já tem um exame entre "
                    + periodo(conflito) + ".");
        }

        // 5. Sem sobreposição para o mesmo paciente, em qualquer sala (cancelados não contam).
        List<Agendamento> conflitosDoPaciente = agendamentoRepository.buscarConflitosDoPaciente(
                paciente.getId(), agendamento.getInicio(), agendamento.getFim(), StatusAgendamento.CANCELADO);
        if (!conflitosDoPaciente.isEmpty()) {
            Agendamento conflito = conflitosDoPaciente.get(0);
            throw new ConflitoException("CONFLITO_PACIENTE", "O paciente " + paciente.getNome()
                    + " já tem um exame entre " + periodo(conflito) + " na " + conflito.getSala().getNome() + ".");
        }

        // 6. Grava. O flush envia o INSERT agora: se uma requisição concorrente gravou um horário conflitante
        // depois da nossa checagem, a EXCLUDE constraint do banco dispara aqui e o handler devolve 409.
        Agendamento salvo = agendamentoRepository.saveAndFlush(agendamento);

        // 7. Converte dentro da transação: paciente, sala e tipo de exame são relações LAZY.
        return AgendamentoMapper.toResponse(salvo);
    }

    /**
     * As regras de transição estão na entidade (Agendamento.alterarStatus); aqui só orquestramos.
     *
     * Não há save: o agendamento foi carregado nesta transação, então é uma entidade gerenciada pelo JPA.
     * No commit, o Hibernate compara o estado atual com o que leu do banco (dirty checking) e gera o UPDATE.
     *
     * Nenhuma checagem de conflito de horário é necessária: as transições possíveis só mantêm o agendamento
     * ativo ou o cancelam (o que libera o horário). Nenhuma reativa um cancelado.
     */
    @Transactional
    public AgendamentoResponse alterarStatus(Long id, AlterarStatusRequest request) {
        Agendamento agendamento = agendamentoRepository.findComRelacoesById(id)
                .orElseThrow(() -> RecursoNaoEncontradoException.agendamento(id));

        agendamento.alterarStatus(request.status(), request.motivoCancelamento());

        return AgendamentoMapper.toResponse(agendamento);
    }

    /**
     * Agenda do dia, com filtros opcionais por sala e por status. Sem filtro de status, todos aparecem,
     * inclusive os cancelados. Uma sala inexistente no filtro só resulta em página vazia (é filtro, não busca).
     * A ordenação é fixa e definida aqui: o cliente escolhe só a página e o tamanho.
     */
    @Transactional(readOnly = true)
    public PaginaResponse<AgendamentoResponse> listarAgendaDoDia(LocalDate data, Long salaId,
            StatusAgendamento status, int page, int size) {
        Specification<Agendamento> filtros = AgendamentoSpecs.doDia(data)
                .and(AgendamentoSpecs.daSala(salaId))
                .and(AgendamentoSpecs.comStatus(status));
        PageRequest pagina = PageRequest.of(page, size, ORDEM_DA_AGENDA);

        // Converte dentro da transação: as relações já vêm carregadas pelo @EntityGraph do repositório.
        return PaginaResponse.de(agendamentoRepository.findAll(filtros, pagina), AgendamentoMapper::toResponse);
    }

    private static String periodo(Agendamento agendamento) {
        return agendamento.getInicio().format(HORA) + " e " + agendamento.getFim().format(HORA);
    }
}
