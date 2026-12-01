package br.com.agendaexames.validation;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class CpfValidoValidatorTest {

    private final CpfValidoValidator validator = new CpfValidoValidator();

    @Test
    void nuloOuEmBrancoFicaParaONotBlank() {
        assertThat(validator.isValid(null, null)).isTrue();
        assertThat(validator.isValid("", null)).isTrue();
        assertThat(validator.isValid("   ", null)).isTrue();
    }

    @Test
    void delegaParaARegraDoCpf() {
        assertThat(validator.isValid("168.995.350-09", null)).isTrue();
        assertThat(validator.isValid("529.982.247-26", null)).isFalse();
    }
}
