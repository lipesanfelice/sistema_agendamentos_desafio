package br.com.agendaexames.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

class StatusAgendamentoTest {

    /** As 16 combinações origem x destino. Só 4 são permitidas. */
    @ParameterizedTest(name = "{0} -> {1}: {2}")
    @CsvSource({
            "AGENDADO,   AGENDADO,   false",
            "AGENDADO,   CONFIRMADO, true",
            "AGENDADO,   REALIZADO,  false",
            "AGENDADO,   CANCELADO,  true",
            "CONFIRMADO, AGENDADO,   false",
            "CONFIRMADO, CONFIRMADO, false",
            "CONFIRMADO, REALIZADO,  true",
            "CONFIRMADO, CANCELADO,  true",
            "REALIZADO,  AGENDADO,   false",
            "REALIZADO,  CONFIRMADO, false",
            "REALIZADO,  REALIZADO,  false",
            "REALIZADO,  CANCELADO,  false",
            "CANCELADO,  AGENDADO,   false",
            "CANCELADO,  CONFIRMADO, false",
            "CANCELADO,  REALIZADO,  false",
            "CANCELADO,  CANCELADO,  false" })
    void podeTransicionarPara(StatusAgendamento origem, StatusAgendamento destino, boolean permitido) {
        assertThat(origem.podeTransicionarPara(destino)).isEqualTo(permitido);
    }

    @ParameterizedTest
    @EnumSource(names = { "REALIZADO", "CANCELADO" })
    void realizadoECanceladoSaoFinais(StatusAgendamento status) {
        assertThat(status.isFinal()).isTrue();
        assertThat(status.transicoesPermitidas()).isEmpty();
    }

    @ParameterizedTest
    @EnumSource(names = { "AGENDADO", "CONFIRMADO" })
    void agendadoEConfirmadoNaoSaoFinais(StatusAgendamento status) {
        assertThat(status.isFinal()).isFalse();
    }

    @ParameterizedTest
    @CsvSource({ "AGENDADO, CONFIRMADO, CANCELADO", "CONFIRMADO, REALIZADO, CANCELADO" })
    void transicoesPermitidasNaOrdemDeDeclaracao(StatusAgendamento origem, StatusAgendamento primeiro,
            StatusAgendamento segundo) {
        assertThat(origem.transicoesPermitidas()).containsExactly(primeiro, segundo);
    }
}
