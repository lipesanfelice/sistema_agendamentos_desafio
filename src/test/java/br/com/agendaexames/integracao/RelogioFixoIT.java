package br.com.agendaexames.integracao;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

/**
 * "Agora" fixo em 01/12/2026 10:00 no horário da clínica. Sem isto, a massa inicial (10/12/2027) deixaria
 * de ser futura em 2028 e os cenários que agendam nessa data passariam a falhar como "agendamento no passado".
 *
 * @Primary e com outro nome: substitui o Clock da aplicação (ClockConfig) em todos os pontos de injeção,
 * inclusive no Bean Validation e no handler de erros.
 */
@TestConfiguration
public class RelogioFixoIT {

    public static final ZoneId ZONA_CLINICA = ZoneId.of("America/Sao_Paulo");
    public static final LocalDateTime AGORA = LocalDateTime.of(2026, 12, 1, 10, 0);

    @Bean
    @Primary
    public Clock relogioFixo() {
        return Clock.fixed(AGORA.atZone(ZONA_CLINICA).toInstant(), ZONA_CLINICA);
    }
}
