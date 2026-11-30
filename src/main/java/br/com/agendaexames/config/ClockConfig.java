package br.com.agendaexames.config;

import java.time.Clock;
import java.time.ZoneId;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Fonte única da data/hora atual da aplicação, no fuso da clínica.
 * Injetar o Clock (em vez de chamar LocalDateTime.now() direto) permite fixar o relógio nos testes.
 */
@Configuration
public class ClockConfig {

    public static final ZoneId ZONA_CLINICA = ZoneId.of("America/Sao_Paulo");

    @Bean
    public Clock clock() {
        return Clock.system(ZONA_CLINICA);
    }
}
