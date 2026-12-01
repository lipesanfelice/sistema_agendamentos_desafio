package br.com.agendaexames.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.notNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.test.util.ReflectionTestUtils;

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
import br.com.agendaexames.repository.AgendamentoRepository;
import br.com.agendaexames.repository.PacienteRepository;
import br.com.agendaexames.repository.SalaRepository;
import br.com.agendaexames.repository.TipoExameRepository;

/**
 * Regras de criação de agendamento, sem banco. "Agora" é 01/12/2026 10:00 no horário da clínica.
 *
 * Os repositórios são mocks; os services de paciente, sala e tipo de exame são reais (só delegam ao
 * repositório), para que os testes de 404 confiram as mensagens verdadeiras.
 *
 * O que estes testes NÃO cobrem: a semântica da sobreposição (encostar não conflita, cancelado não conta)
 * está na query JPQL, que aqui é mockada. Ela é verificada contra o PostgreSQL real nos testes de
 * integração (AgendamentoRepositoryIT). Aqui verificamos que o service chama as consultas com os parâmetros certos
 * (início truncado, fim calculado e CANCELADO) e reage corretamente ao que elas devolvem.
 */
@ExtendWith(MockitoExtension.class)
class AgendamentoServiceTest {

    private static final ZoneId ZONA = ZoneId.of("America/Sao_Paulo");
    private static final LocalDateTime AGORA = LocalDateTime.of(2026, 12, 1, 10, 0);
    private static final LocalDateTime DIA_DOS_EXAMES = LocalDateTime.of(2027, 12, 10, 0, 0);

    @Mock
    private AgendamentoRepository agendamentoRepository;
    @Mock
    private PacienteRepository pacienteRepository;
    @Mock
    private SalaRepository salaRepository;
    @Mock
    private TipoExameRepository tipoExameRepository;

    private AgendamentoService agendamentoService;

    // Massa equivalente à do enunciado.
    private final Paciente ana = paciente(1L, "Ana Paula Rocha", "52998224725");
    private final Paciente carla = paciente(3L, "Carla Mendes Souza", "34281346058");
    private final Sala salaRx1 = sala(1L, "Sala RX 1", true);
    private final Sala salaUs1 = sala(2L, "Sala US 1", true);
    private final Sala salaRx2Inativa = sala(4L, "Sala RX 2", false);
    private final TipoExame raioX = tipoExame(1L, "Raio-X de tórax", 15);

    @BeforeEach
    void montarService() {
        Clock relogio = Clock.fixed(ZonedDateTime.of(AGORA, ZONA).toInstant(), ZONA);
        agendamentoService = new AgendamentoService(agendamentoRepository,
                new PacienteService(pacienteRepository),
                new SalaService(salaRepository),
                new TipoExameService(tipoExameRepository),
                relogio);
    }

    @Nested
    class Sucesso {

        @Test
        void calculaOFimNasceAgendadoEGrava() {
            // Cenário 1: Carla na Sala RX 1, 08:30, Raio-X (15 min), no horário de um agendamento cancelado.
            existem(carla, salaRx1, raioX);
            semConflitos();
            simularSaveComId(5L);

            AgendamentoResponse response = agendamentoService.criar(
                    new AgendamentoRequest(3L, 1L, 1L, DIA_DOS_EXAMES.withHour(8).withMinute(30)));

            Agendamento salvo = salvo();
            assertThat(salvo.getInicio()).isEqualTo(DIA_DOS_EXAMES.withHour(8).withMinute(30));
            assertThat(salvo.getFim()).isEqualTo(DIA_DOS_EXAMES.withHour(8).withMinute(45));
            assertThat(salvo.getStatus()).isEqualTo(StatusAgendamento.AGENDADO);
            assertThat(salvo.getMotivoCancelamento()).isNull();
            assertThat(salvo.getPaciente()).isSameAs(carla);
            assertThat(salvo.getSala()).isSameAs(salaRx1);
            assertThat(salvo.getTipoExame()).isSameAs(raioX);

            assertThat(response.id()).isEqualTo(5L);
            assertThat(response.paciente().nome()).isEqualTo("Carla Mendes Souza");
            assertThat(response.sala().nome()).isEqualTo("Sala RX 1");
            assertThat(response.tipoExame().duracaoMinutos()).isEqualTo(15);
            assertThat(response.fim()).isEqualTo(DIA_DOS_EXAMES.withHour(8).withMinute(45));
            assertThat(response.status()).isEqualTo(StatusAgendamento.AGENDADO);
        }

        @ParameterizedTest(name = "{0} min: 08:30 -> {1}")
        @CsvSource({ "15, 08:45", "20, 08:50", "30, 09:00" })
        void fimEInicioMaisADuracaoDoTipoDeExame(int duracao, String fimEsperado) {
            TipoExame tipo = tipoExame(9L, "Exame de " + duracao + " min", duracao);
            existem(ana, salaRx1, tipo);
            semConflitos();
            simularSaveComId(5L);

            agendamentoService.criar(new AgendamentoRequest(1L, 1L, 9L, DIA_DOS_EXAMES.withHour(8).withMinute(30)));

            assertThat(salvo().getFim().toLocalTime()).hasToString(fimEsperado);
        }

        @Test
        void truncaOsSegundosDoInicio() {
            existem(ana, salaRx1, raioX);
            semConflitos();
            simularSaveComId(5L);

            agendamentoService.criar(new AgendamentoRequest(1L, 1L, 1L,
                    LocalDateTime.of(2027, 12, 10, 8, 30, 45, 123_000_000)));

            assertThat(salvo().getInicio()).isEqualTo(LocalDateTime.of(2027, 12, 10, 8, 30, 0));
            assertThat(salvo().getFim()).isEqualTo(LocalDateTime.of(2027, 12, 10, 8, 45, 0));
        }

        @Test
        void consultaConflitosComOInicioTruncadoOFimCalculadoECancelado() {
            existem(carla, salaRx1, raioX);
            semConflitos();
            simularSaveComId(5L);

            agendamentoService.criar(new AgendamentoRequest(3L, 1L, 1L,
                    LocalDateTime.of(2027, 12, 10, 8, 30, 59)));

            LocalDateTime inicio = LocalDateTime.of(2027, 12, 10, 8, 30);
            LocalDateTime fim = LocalDateTime.of(2027, 12, 10, 8, 45);
            verify(agendamentoRepository).buscarConflitosNaSala(1L, inicio, fim, StatusAgendamento.CANCELADO);
            verify(agendamentoRepository).buscarConflitosDoPaciente(3L, inicio, fim, StatusAgendamento.CANCELADO);
        }
    }

    @Nested
    class RecursosInexistentes {

        @Test
        void pacienteInexistente() {
            when(pacienteRepository.findById(99L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> criar(99L, 1L, 1L, DIA_DOS_EXAMES.withHour(10)))
                    .isInstanceOf(RecursoNaoEncontradoException.class)
                    .hasMessage("Paciente 99 não encontrado.");
            verifyNoInteractions(agendamentoRepository);
        }

        @Test
        void salaInexistente() {
            when(pacienteRepository.findById(1L)).thenReturn(Optional.of(ana));
            when(salaRepository.findById(9L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> criar(1L, 9L, 1L, DIA_DOS_EXAMES.withHour(10)))
                    .isInstanceOf(RecursoNaoEncontradoException.class)
                    .hasMessage("Sala 9 não encontrada.");
            verifyNoInteractions(agendamentoRepository);
        }

        @Test
        void tipoDeExameInexistente() {
            when(pacienteRepository.findById(1L)).thenReturn(Optional.of(ana));
            when(salaRepository.findById(1L)).thenReturn(Optional.of(salaRx1));
            when(tipoExameRepository.findById(9L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> criar(1L, 1L, 9L, DIA_DOS_EXAMES.withHour(10)))
                    .isInstanceOf(RecursoNaoEncontradoException.class)
                    .hasMessage("Tipo de exame 9 não encontrado.");
            verifyNoInteractions(agendamentoRepository);
        }
    }

    @Nested
    class RegrasDeNegocio {

        @Test
        void salaInativa() {
            // Cenário 4.
            existem(ana, salaRx2Inativa, raioX);

            assertThatThrownBy(() -> criar(1L, 4L, 1L, DIA_DOS_EXAMES.withHour(10)))
                    .isInstanceOf(RegraNegocioException.class)
                    .hasMessage("A Sala RX 2 está inativa.")
                    .extracting("codigo").isEqualTo("SALA_INATIVA");
            // Nem chega a consultar conflitos, e nada é gravado.
            verifyNoInteractions(agendamentoRepository);
        }

        @Test
        void salaInativaTemPrioridadeSobreOPassado() {
            existem(ana, salaRx2Inativa, raioX);

            assertThatThrownBy(() -> criar(1L, 4L, 1L, LocalDateTime.of(2025, 1, 10, 8, 0)))
                    .extracting("codigo").isEqualTo("SALA_INATIVA");
        }

        @Test
        void umMinutoAntesDeAgoraEPassado() {
            // Cenário 5 é o mesmo caso com uma data bem mais antiga (2025-01-10T08:00).
            existem(ana, salaRx1, raioX);

            assertThatThrownBy(() -> criar(1L, 1L, 1L, AGORA.minusMinutes(1)))
                    .isInstanceOf(RegraNegocioException.class)
                    .hasMessage("Não é permitido agendar no passado.")
                    .extracting("codigo").isEqualTo("AGENDAMENTO_NO_PASSADO");
            verifyNoInteractions(agendamentoRepository);
        }

        @Test
        void exatamenteAgoraEPermitido() {
            existem(ana, salaRx1, raioX);
            semConflitos();
            simularSaveComId(5L);

            AgendamentoResponse response = criar(1L, 1L, 1L, AGORA);

            assertThat(response.inicio()).isEqualTo(AGORA);
        }

        @Test
        void conflitoNaSala() {
            // Cenário 2: Diego na Sala RX 1 às 08:10, mas a Ana já tem exame das 08:00 às 08:15.
            Paciente diego = paciente(4L, "Diego Fernandes Alves", "71359820450");
            existem(diego, salaRx1, raioX);
            Agendamento daAna = Agendamento.agendar(ana, salaRx1, raioX, DIA_DOS_EXAMES.withHour(8));
            when(agendamentoRepository.buscarConflitosNaSala(any(), any(), any(), any())).thenReturn(List.of(daAna));

            assertThatThrownBy(() -> criar(4L, 1L, 1L, DIA_DOS_EXAMES.withHour(8).withMinute(10)))
                    .isInstanceOf(ConflitoException.class)
                    .hasMessage("A Sala RX 1 já tem um exame entre 08:00 e 08:15.")
                    .extracting("codigo").isEqualTo("CONFLITO_SALA");
            verify(agendamentoRepository, never()).buscarConflitosDoPaciente(any(), any(), any(), any());
            verify(agendamentoRepository, never()).saveAndFlush(any());
        }

        @Test
        void conflitoDoPacienteCitaASalaDoOutroExame() {
            // Cenário 3: Carla na Sala TC 1 às 09:20, mas já tem exame das 09:00 às 09:30 na Sala US 1.
            Sala salaTc1 = sala(3L, "Sala TC 1", true);
            TipoExame tomografia = tipoExame(3L, "Tomografia de crânio", 20);
            existem(carla, salaTc1, tomografia);
            TipoExame ultrassom = tipoExame(2L, "Ultrassom de abdome total", 30);
            Agendamento daCarla = Agendamento.agendar(carla, salaUs1, ultrassom, DIA_DOS_EXAMES.withHour(9));
            when(agendamentoRepository.buscarConflitosNaSala(any(), any(), any(), any())).thenReturn(List.of());
            when(agendamentoRepository.buscarConflitosDoPaciente(any(), any(), any(), any())).thenReturn(List.of(daCarla));

            assertThatThrownBy(() -> criar(3L, 3L, 3L, DIA_DOS_EXAMES.withHour(9).withMinute(20)))
                    .isInstanceOf(ConflitoException.class)
                    .hasMessage("O paciente Carla Mendes Souza já tem um exame entre 09:00 e 09:30 na Sala US 1.")
                    .extracting("codigo").isEqualTo("CONFLITO_PACIENTE");
            verify(agendamentoRepository, never()).saveAndFlush(any());
        }
    }


    @Nested
    class AlterarStatus {

        @Test
        void agendamentoInexistente() {
            when(agendamentoRepository.findComRelacoesById(99L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> agendamentoService.alterarStatus(99L,
                    new AlterarStatusRequest(StatusAgendamento.CONFIRMADO, null)))
                    .isInstanceOf(RecursoNaoEncontradoException.class)
                    .hasMessage("Agendamento 99 não encontrado.");
        }

        @Test
        void sucessoDevolveOAgendamentoComONovoStatusSemChamarSave() {
            // Cenário 9: agendamento 1 (AGENDADO) passa para CONFIRMADO.
            Agendamento agendamento = Agendamento.agendar(ana, salaRx1, raioX, DIA_DOS_EXAMES.withHour(8));
            ReflectionTestUtils.setField(agendamento, "id", 1L);
            when(agendamentoRepository.findComRelacoesById(1L)).thenReturn(Optional.of(agendamento));

            AgendamentoResponse response = agendamentoService.alterarStatus(1L,
                    new AlterarStatusRequest(StatusAgendamento.CONFIRMADO, null));

            assertThat(response.id()).isEqualTo(1L);
            assertThat(response.status()).isEqualTo(StatusAgendamento.CONFIRMADO);
            assertThat(response.paciente().nome()).isEqualTo("Ana Paula Rocha");
            assertThat(agendamento.getStatus()).isEqualTo(StatusAgendamento.CONFIRMADO);
            // Quem grava é o dirty checking do JPA no commit, não uma chamada explícita.
            verify(agendamentoRepository, never()).save(any());
            verify(agendamentoRepository, never()).saveAndFlush(any());
        }

        @Test
        void recusaDaEntidadeChegaAoChamador() {
            Agendamento agendamento = Agendamento.agendar(carla, salaUs1, raioX, DIA_DOS_EXAMES.withHour(9));
            when(agendamentoRepository.findComRelacoesById(3L)).thenReturn(Optional.of(agendamento));

            assertThatThrownBy(() -> agendamentoService.alterarStatus(3L,
                    new AlterarStatusRequest(StatusAgendamento.CANCELADO, null)))
                    .isInstanceOf(RegraNegocioException.class)
                    .hasMessage("O cancelamento exige um motivo.");
            assertThat(agendamento.getStatus()).isEqualTo(StatusAgendamento.AGENDADO);
        }
    }


    @Nested
    class ListarAgendaDoDia {

        @Test
        @SuppressWarnings("unchecked")
        void montaAPaginaComOrdenacaoFixaPorInicioEId() {
            when(agendamentoRepository.findAll(any(Specification.class), any(Pageable.class)))
                    .thenReturn(new PageImpl<>(List.of(), PageRequest.of(2, 5), 0));

            agendamentoService.listarAgendaDoDia(LocalDate.of(2027, 12, 10), 1L, StatusAgendamento.AGENDADO, 2, 5);

            ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
            verify(agendamentoRepository).findAll(any(Specification.class), captor.capture());
            Pageable pageable = captor.getValue();
            assertThat(pageable.getPageNumber()).isEqualTo(2);
            assertThat(pageable.getPageSize()).isEqualTo(5);
            assertThat(pageable.getSort()).containsExactly(Sort.Order.asc("inicio"), Sort.Order.asc("id"));
        }

        @Test
        @SuppressWarnings("unchecked")
        void converteOPageEmPaginaResponse() {
            // Segunda página (tamanho 2) de uma agenda com 4 agendamentos.
            Agendamento cancelado = Agendamento.agendar(ana, salaRx1, raioX, DIA_DOS_EXAMES.withHour(8).withMinute(30));
            ReflectionTestUtils.setField(cancelado, "id", 4L);
            Agendamento daCarla = Agendamento.agendar(carla, salaUs1, raioX, DIA_DOS_EXAMES.withHour(9));
            ReflectionTestUtils.setField(daCarla, "id", 3L);
            when(agendamentoRepository.findAll(any(Specification.class), any(Pageable.class)))
                    .thenReturn(new PageImpl<>(List.of(cancelado, daCarla), PageRequest.of(1, 2), 4));

            PaginaResponse<AgendamentoResponse> pagina =
                    agendamentoService.listarAgendaDoDia(LocalDate.of(2027, 12, 10), null, null, 1, 2);

            assertThat(pagina.conteudo()).extracting(AgendamentoResponse::id).containsExactly(4L, 3L);
            assertThat(pagina.conteudo().get(1).sala().nome()).isEqualTo("Sala US 1");
            assertThat(pagina.pagina()).isEqualTo(1);
            assertThat(pagina.tamanho()).isEqualTo(2);
            assertThat(pagina.totalElementos()).isEqualTo(4);
            assertThat(pagina.totalPaginas()).isEqualTo(2);
        }

        @Test
        @SuppressWarnings("unchecked")
        void filtrosOpcionaisNulosNaoQuebram() {
            when(agendamentoRepository.findAll(any(Specification.class), any(Pageable.class)))
                    .thenReturn(new PageImpl<>(List.of(), PageRequest.of(0, 20), 0));

            PaginaResponse<AgendamentoResponse> pagina =
                    agendamentoService.listarAgendaDoDia(LocalDate.of(2027, 12, 11), null, null, 0, 20);

            verify(agendamentoRepository).findAll((Specification<Agendamento>) notNull(), any(Pageable.class));
            assertThat(pagina.conteudo()).isEmpty();
            assertThat(pagina.totalElementos()).isZero();
        }
    }

    // ---------------------------------------------------------------------------------------------

    private AgendamentoResponse criar(Long pacienteId, Long salaId, Long tipoExameId, LocalDateTime inicio) {
        return agendamentoService.criar(new AgendamentoRequest(pacienteId, salaId, tipoExameId, inicio));
    }

    private void existem(Paciente paciente, Sala sala, TipoExame tipoExame) {
        when(pacienteRepository.findById(paciente.getId())).thenReturn(Optional.of(paciente));
        when(salaRepository.findById(sala.getId())).thenReturn(Optional.of(sala));
        when(tipoExameRepository.findById(tipoExame.getId())).thenReturn(Optional.of(tipoExame));
    }

    private void semConflitos() {
        when(agendamentoRepository.buscarConflitosNaSala(any(), any(), any(), any())).thenReturn(List.of());
        when(agendamentoRepository.buscarConflitosDoPaciente(any(), any(), any(), any())).thenReturn(List.of());
    }

    private void simularSaveComId(Long id) {
        when(agendamentoRepository.saveAndFlush(any(Agendamento.class))).thenAnswer(invocacao -> {
            Agendamento agendamento = invocacao.getArgument(0);
            ReflectionTestUtils.setField(agendamento, "id", id);
            return agendamento;
        });
    }

    private Agendamento salvo() {
        ArgumentCaptor<Agendamento> captor = ArgumentCaptor.forClass(Agendamento.class);
        verify(agendamentoRepository).saveAndFlush(captor.capture());
        return captor.getValue();
    }

    private static Paciente paciente(Long id, String nome, String cpf) {
        Paciente paciente = new Paciente(nome, cpf, LocalDate.of(1990, 1, 1), null, null);
        ReflectionTestUtils.setField(paciente, "id", id);
        return paciente;
    }

    private static Sala sala(Long id, String nome, boolean ativa) {
        Sala sala = new Sala(nome, ativa);
        ReflectionTestUtils.setField(sala, "id", id);
        return sala;
    }

    private static TipoExame tipoExame(Long id, String nome, int duracao) {
        TipoExame tipoExame = new TipoExame(nome, duracao);
        ReflectionTestUtils.setField(tipoExame, "id", id);
        return tipoExame;
    }
}
