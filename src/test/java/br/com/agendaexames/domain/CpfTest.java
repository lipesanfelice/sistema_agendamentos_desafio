package br.com.agendaexames.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class CpfTest {

    @ParameterizedTest
    @ValueSource(strings = { "52998224725", "168.995.350-09", "905.127.386-02", "34281346058", "71359820450" })
    void aceitaCpfsValidosComESemMascara(String cpf) {
        assertThat(Cpf.isValido(cpf)).isTrue();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {
            "529.982.247-26", // dígito verificador errado (o certo é 25)
            "111.111.111-11", // todos os dígitos iguais
            "00000000000",    // todos os dígitos iguais
            "1234567890",     // 10 dígitos
            "123456789012",   // 12 dígitos
            "529.982.247-2A", // letra
            "529 982 247 25", // espaços internos não são máscara
            "529/982/247-25", // barra não é máscara
            " " })
    void recusaCpfsInvalidos(String cpf) {
        assertThat(Cpf.isValido(cpf)).isFalse();
    }

    @Test
    void normalizarRemoveSoPontosEHifen() {
        assertThat(Cpf.normalizar("168.995.350-09")).isEqualTo("16899535009");
        assertThat(Cpf.normalizar("16899535009")).isEqualTo("16899535009");
        assertThat(Cpf.normalizar("529 982 247 25")).isEqualTo("529 982 247 25");
        assertThat(Cpf.normalizar(null)).isNull();
    }
}
