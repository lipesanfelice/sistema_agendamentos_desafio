package br.com.agendaexames.dto;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Set;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

/** Testa as anotações dos DTOs direto com o Validator do Jakarta, sem Spring. */
class ValidacaoSalaETipoExameRequestTest {

    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void criarValidator() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void fecharValidator() {
        factory.close();
    }

    @ParameterizedTest
    @ValueSource(ints = { 0, -5 })
    void recusaDuracaoZeroOuNegativa(int duracao) {
        assertThat(mensagens(new TipoExameRequest("Ressonância de joelho", duracao)))
                .containsExactly("A duração deve ser maior que zero.");
    }

    @ParameterizedTest
    @NullSource
    void recusaDuracaoNula(Integer duracao) {
        assertThat(mensagens(new TipoExameRequest("Ressonância de joelho", duracao)))
                .containsExactly("A duração é obrigatória.");
    }

    @ParameterizedTest
    @ValueSource(strings = { "", "   " })
    void recusaNomeDoTipoDeExameEmBranco(String nome) {
        assertThat(mensagens(new TipoExameRequest(nome, 40))).containsExactly("O nome é obrigatório.");
    }

    @Test
    void aceitaTipoDeExameValido() {
        assertThat(mensagens(new TipoExameRequest("Ressonância de joelho", 40))).isEmpty();
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = { "", "   " })
    void recusaNomeDaSalaEmBranco(String nome) {
        assertThat(mensagens(new SalaRequest(nome, null))).containsExactly("O nome é obrigatório.");
    }

    @Test
    void salaComAtivaOmitidaEValida() {
        assertThat(mensagens(new SalaRequest("Sala RM 1", null))).isEmpty();
    }

    private static Set<String> mensagens(Object request) {
        return validator.validate(request).stream()
                .map(ConstraintViolation::getMessage)
                .collect(java.util.stream.Collectors.toSet());
    }
}
