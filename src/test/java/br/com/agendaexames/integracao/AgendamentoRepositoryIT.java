package br.com.agendaexames.integracao;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;

import br.com.agendaexames.domain.Agendamento;
import br.com.agendaexames.domain.StatusAgendamento;
import br.com.agendaexames.dto.AgendamentoResponse;
import br.com.agendaexames.dto.PaginaResponse;
import br.com.agendaexames.repository.AgendamentoRepository;
import br.com.agendaexames.repository.PacienteRepository;
import br.com.agendaexames.repository.SalaRepository;
import br.com.agendaexames.repository.TipoExameRepository;
import br.com.agendaexames.service.AgendamentoService;

/**
 * Semântica das consultas contra o PostgreSQL real, sobre a massa inicial. Os testes unitários mockam
 * o repositório; aqui se prova que o SQL gerado faz o que as regras dizem.
 *
 * Sala RX 1 (id 1) em 10/12/2027:  [1] 08:00-08:15 AGENDADO | [2] 08:15-08:30 CONFIRMADO | [4] 08:30-08:45 CANCELADO
 * Sala US 1 (id 2) em 10/12/2027:  [3] 09:00-09:30 AGENDADO (paciente 3, Carla)
 */
class AgendamentoRepositoryIT extends IntegracaoBaseIT {

    private static final LocalDate DIA = LocalDate.of(2027, 12, 10);

    @Autowired
    private AgendamentoRepository agendamentoRepository;
    @Autowired
    private PacienteRepository pacienteRepository;
    @Autowired
    private SalaRepository salaRepository;
    @Autowired
    private TipoExameRepository tipoExameRepository;
    @Autowired
    private AgendamentoService agendamentoService;

    @Nested
    class ConflitosNaSala {

        @ParameterizedTest(name = "{0}: {1}-{2} na sala {3} conflita com {4}")
        @CsvSource(delimiter = ';', value = {
                "encosta antes;                 07:45; 08:00; 1; ''",
                "mesmo horário do cancelado;    08:30; 08:45; 1; ''",
                "depois de todos;               08:45; 09:00; 1; ''",
                "atravessa dois;                08:10; 08:25; 1; 1,2",
                "parcial no início;             07:50; 08:05; 1; 1",
                "parcial no fim;                08:25; 08:40; 1; 2",
                "contido;                       08:05; 08:10; 1; 1",
                "contém todos;                  07:00; 10:00; 1; 1,2",
                "mesmo horário em outra sala;   08:00; 08:15; 3; ''" })
        void buscarConflitosNaSala(String caso, String inicio, String fim, long salaId, String idsEsperados) {
            List<Agendamento> conflitos = agendamentoRepository.buscarConflitosNaSala(
                    salaId, as(inicio), as(fim), StatusAgendamento.CANCELADO);

            assertThat(ids(conflitos)).as(caso).isEqualTo(parseIds(idsEsperados));
            // O cancelado (id 4) nunca aparece, mesmo nos intervalos que o cobrem.
            assertThat(ids(conflitos)).doesNotContain(4L);
        }
    }

    @Nested
    class ConflitosDoPaciente {

        @Test
        void sobrepostoEmOutraSalaConflitaETrazASala() {
            List<Agendamento> conflitos = agendamentoRepository.buscarConflitosDoPaciente(
                    3L, as("09:20"), as("09:40"), StatusAgendamento.CANCELADO);

            assertThat(ids(conflitos)).containsExactly(3L);
            // join fetch: a sala já vem carregada, fora de qualquer transação.
            assertThat(conflitos.get(0).getSala().getNome()).isEqualTo("Sala US 1");
        }

        @Test
        void encostadoNoFimNaoConflita() {
            assertThat(agendamentoRepository.buscarConflitosDoPaciente(
                    3L, as("09:30"), as("09:50"), StatusAgendamento.CANCELADO)).isEmpty();
        }

        @Test
        void exameCanceladoDoPacienteNaoConta() {
            // O paciente 4 só tem o agendamento cancelado (08:30-08:45).
            assertThat(agendamentoRepository.buscarConflitosDoPaciente(
                    4L, as("08:30"), as("08:45"), StatusAgendamento.CANCELADO)).isEmpty();
        }
    }

    @Nested
    class AgendaDoDia {

        @Test
        void diaInteiroOrdenadoPeloInicioComTodosOsStatus() {
            assertThat(idsDaAgenda(DIA, null, null)).containsExactly(1L, 2L, 4L, 3L);
        }

        @Test
        void filtrosCombinados() {
            assertThat(idsDaAgenda(DIA, 1L, null)).containsExactly(1L, 2L, 4L);
            assertThat(idsDaAgenda(DIA, null, StatusAgendamento.AGENDADO)).containsExactly(1L, 3L);
            assertThat(idsDaAgenda(DIA, 1L, StatusAgendamento.CANCELADO)).containsExactly(4L);
            assertThat(idsDaAgenda(DIA, 2L, StatusAgendamento.CONFIRMADO)).isEmpty();
            assertThat(idsDaAgenda(DIA, 999L, null)).isEmpty();
        }

        @Test
        void limitesDoDiaIncluemAMeiaNoiteDoDiaEExcluemADoDiaSeguinte() {
            // 23:50 + 20 min termina 00:10 do dia seguinte: o exame da meia-noite seguinte fica em outra sala.
            Long fimDoDia = agendar(1L, 3L, LocalDateTime.of(2027, 12, 10, 23, 50));
            Long meiaNoiteSeguinte = agendar(2L, 2L, LocalDateTime.of(2027, 12, 11, 0, 0));
            Long meiaNoiteDoDia = agendar(1L, 2L, LocalDateTime.of(2027, 12, 10, 0, 0));

            assertThat(idsDaAgenda(DIA, null, null))
                    .contains(fimDoDia, meiaNoiteDoDia)
                    .doesNotContain(meiaNoiteSeguinte)
                    .first().isEqualTo(meiaNoiteDoDia);
            assertThat(idsDaAgenda(DIA.plusDays(1), null, null)).containsExactly(meiaNoiteSeguinte);
        }

        @Test
        void mesmoInicioEmSalasDiferentesDesempataPeloId() {
            Long primeiro = agendar(1L, 3L, LocalDateTime.of(2027, 12, 10, 10, 0));
            Long segundo = agendar(2L, 2L, LocalDateTime.of(2027, 12, 10, 10, 0));

            assertThat(idsDaAgenda(DIA, null, null)).endsWith(primeiro, segundo);
        }

        @Test
        void paginacaoNoBanco() {
            PaginaResponse<AgendamentoResponse> pagina = agendamentoService.listarAgendaDoDia(DIA, null, null, 1, 2);

            assertThat(pagina.conteudo()).extracting(AgendamentoResponse::id).containsExactly(4L, 3L);
            assertThat(pagina.totalElementos()).isEqualTo(4);
            assertThat(pagina.totalPaginas()).isEqualTo(2);
        }

        private List<Long> idsDaAgenda(LocalDate data, Long salaId, StatusAgendamento status) {
            return agendamentoService.listarAgendaDoDia(data, salaId, status, 0, 100).conteudo().stream()
                    .map(AgendamentoResponse::id)
                    .toList();
        }

        /** Grava direto pelo repositório (tipo de exame 3, Tomografia, 20 min) e devolve o id gerado. */
        private Long agendar(Long pacienteId, Long salaId, LocalDateTime inicio) {
            Agendamento agendamento = Agendamento.agendar(
                    pacienteRepository.findById(pacienteId).orElseThrow(),
                    salaRepository.findById(salaId).orElseThrow(),
                    tipoExameRepository.findById(3L).orElseThrow(),
                    inicio);
            return agendamentoRepository.saveAndFlush(agendamento).getId();
        }
    }

    // ---------------------------------------------------------------------------------------------

    private static LocalDateTime as(String hora) {
        return DIA.atTime(java.time.LocalTime.parse(hora));
    }

    private static List<Long> ids(List<Agendamento> agendamentos) {
        return agendamentos.stream().map(Agendamento::getId).toList();
    }

    private static List<Long> parseIds(String ids) {
        if (ids.isBlank()) {
            return List.of();
        }
        return java.util.Arrays.stream(ids.split(",")).map(String::trim).map(Long::valueOf).toList();
    }
}
