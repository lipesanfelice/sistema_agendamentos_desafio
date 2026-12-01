package br.com.agendaexames.config;

import java.time.Clock;

import org.springframework.boot.autoconfigure.validation.ValidationConfigurationCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Faz o Bean Validation usar o mesmo Clock da aplicação. Sem isto, @PastOrPresent e @Future
 * usariam o relógio e o fuso da JVM, e não o fuso da clínica.
 */
@Configuration
public class ValidacaoConfig {

    @Bean
    public ValidationConfigurationCustomizer relogioDaValidacao(Clock clock) {
        return configuration -> configuration.clockProvider(() -> clock);
    }
}
