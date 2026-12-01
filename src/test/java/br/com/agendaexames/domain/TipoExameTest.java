package br.com.agendaexames.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

class TipoExameTest {

    @Test
    void criaComNomeSemEspacosNasPontas() {
        TipoExame tipo = new TipoExame("  Ressonância de joelho ", 40);

        assertThat(tipo.getNome()).isEqualTo("Ressonância de joelho");
        assertThat(tipo.getDuracaoMinutos()).isEqualTo(40);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(ints = { 0, -5 })
    void recusaDuracaoQueNaoSejaPositiva(Integer duracao) {
        assertThatThrownBy(() -> new TipoExame("Raio-X", duracao))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("A duração deve ser maior que zero.");
    }
}
