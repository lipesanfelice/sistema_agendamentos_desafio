package br.com.agendaexames.integracao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;

import br.com.agendaexames.domain.Agendamento;
import br.com.agendaexames.repository.AgendamentoRepository;
import br.com.agendaexames.repository.PacienteRepository;
import br.com.agendaexames.repository.SalaRepository;
import br.com.agendaexames.repository.TipoExameRepository;

/**
 * Rede de segurança do banco: as EXCLUDE constraints barram sobreposições mesmo quando a gravação não passa
 * pelas validações do service (gravação direta pelo repositório, ou requisições simultâneas).
 */
class RestricoesBancoIT extends IntegracaoBaseIT {

    @Autowired
    private AgendamentoRepository agendamentoRepository;
    @Autowired
    private PacienteRepository pacienteRepository;
    @Autowired
    private SalaRepository salaRepository;
    @Autowired
    private TipoExameRepository tipoExameRepository;
    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void sobreposicaoNaMesmaSalaViolaAConstraintDaSala() {
        // Diego (4) na Sala RX 1 às 08:05, por cima do 08:00-08:15 da Ana.
        Agendamento sobreposto = novo(4L, 1L, LocalDateTime.of(2027, 12, 10, 8, 5));

        assertThatThrownBy(() -> agendamentoRepository.saveAndFlush(sobreposto))
                .isInstanceOf(DataIntegrityViolationException.class)
                .satisfies(e -> assertThat(((DataIntegrityViolationException) e).getMostSpecificCause().getMessage())
                        .contains("ex_agendamento_sala_sobreposicao"));
        assertThat(totalDeAgendamentos()).isEqualTo(4);
    }

    @Test
    void pacienteEmDoisLugaresAoMesmoTempoViolaAConstraintDoPaciente() {
        // Carla (3) na Sala TC 1 às 09:20, mas já está na Sala US 1 das 09:00 às 09:30.
        Agendamento sobreposto = novo(3L, 3L, LocalDateTime.of(2027, 12, 10, 9, 20));

        assertThatThrownBy(() -> agendamentoRepository.saveAndFlush(sobreposto))
                .isInstanceOf(DataIntegrityViolationException.class)
                .satisfies(e -> assertThat(((DataIntegrityViolationException) e).getMostSpecificCause().getMessage())
                        .contains("ex_agendamento_paciente_sobreposicao"));
        assertThat(totalDeAgendamentos()).isEqualTo(4);
    }

    @Test
    void sobreposicaoComUmCanceladoEPermitida() {
        // Carla (3) na Sala RX 1 às 08:30: o 08:30-08:45 dessa sala está cancelado.
        Agendamento noHorarioDoCancelado = novo(3L, 1L, LocalDateTime.of(2027, 12, 10, 8, 30));

        Agendamento salvo = agendamentoRepository.saveAndFlush(noHorarioDoCancelado);

        assertThat(salvo.getId()).isEqualTo(5L);
        assertThat(totalDeAgendamentos()).isEqualTo(5);
    }

    /**
     * Várias requisições ao mesmo tempo para o mesmo horário livre da mesma sala (pacientes diferentes).
     * Independentemente de quem passa pela checagem do service, o resultado final é determinístico:
     * exatamente uma é criada e todas as outras recebem 409, seja pelo service (CONFLITO_SALA) ou pela
     * EXCLUDE constraint (CONFLITO).
     */
    @Test
    void requisicoesSimultaneasParaOMesmoHorarioCriamUmaSo() throws Exception {
        long[] pacientes = { 1L, 2L, 3L, 4L };
        ExecutorService executor = Executors.newFixedThreadPool(pacientes.length);
        CountDownLatch largada = new CountDownLatch(1);
        try {
            List<Future<Integer>> respostas = new ArrayList<>();
            for (long pacienteId : pacientes) {
                respostas.add(executor.submit(() -> {
                    largada.await(); // todas as threads disparam juntas
                    return mockMvc.perform(post("/agendamentos").contentType(MediaType.APPLICATION_JSON).content(
                                    "{\"pacienteId\": " + pacienteId + ", \"salaId\": 3, \"tipoExameId\": 3, "
                                            + "\"inicio\": \"2027-12-10T14:00:00\"}"))
                            .andReturn().getResponse().getStatus();
                }));
            }
            largada.countDown();

            List<Integer> status = new ArrayList<>();
            for (Future<Integer> resposta : respostas) {
                status.add(resposta.get());
            }

            Map<Integer, Long> porStatus = status.stream()
                    .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));
            assertThat(porStatus).containsOnlyKeys(201, 409);
            assertThat(porStatus.get(201)).isEqualTo(1L);
            assertThat(porStatus.get(409)).isEqualTo(pacientes.length - 1L);
            assertThat(jdbc.queryForObject(
                    "SELECT count(*) FROM agendamento WHERE sala_id = 3 AND status <> 'CANCELADO'", Integer.class))
                    .isEqualTo(1);
        } finally {
            executor.shutdownNow();
        }
    }

    private Agendamento novo(Long pacienteId, Long salaId, LocalDateTime inicio) {
        return Agendamento.agendar(
                pacienteRepository.findById(pacienteId).orElseThrow(),
                salaRepository.findById(salaId).orElseThrow(),
                tipoExameRepository.findById(1L).orElseThrow(),
                inicio);
    }

    private Integer totalDeAgendamentos() {
        return jdbc.queryForObject("SELECT count(*) FROM agendamento", Integer.class);
    }
}
