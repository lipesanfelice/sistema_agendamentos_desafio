package br.com.agendaexames.support;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;

/**
 * Relógio fixo para os testes web: "agora" é 15/01/2027 12:00 no horário da clínica.
 * Por ser @TestConfiguration, não é carregado pela varredura de componentes: cada teste o importa com @Import.
 */
@TestConfiguration
public class RelogioFixoConfig {

    public static final ZoneId ZONA_CLINICA = ZoneId.of("America/Sao_Paulo");
    public static final Instant AGORA = Instant.parse("2027-01-15T15:00:00Z");

    @Bean
    public Clock clock() {
        return Clock.fixed(AGORA, ZONA_CLINICA);
    }
}
