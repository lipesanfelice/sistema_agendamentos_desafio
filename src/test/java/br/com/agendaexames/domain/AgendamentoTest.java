package br.com.agendaexames.domain;

import static br.com.agendaexames.domain.StatusAgendamento.AGENDADO;
import static br.com.agendaexames.domain.StatusAgendamento.CANCELADO;
import static br.com.agendaexames.domain.StatusAgendamento.CONFIRMADO;
import static br.com.agendaexames.domain.StatusAgendamento.REALIZADO;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import br.com.agendaexames.exception.RegraNegocioException;

/** Regras da entidade, sem Spring e sem banco. */
class AgendamentoTest {

    @Nested
    class Criacao {

        @Test
        void nasceAgendadoSemMotivoEComOFimCalculado() {
            Agendamento agendamento = novoAgendamento();

            assertThat(agendamento.getStatus()).isEqualTo(AGENDADO);
            assertThat(agendamento.getMotivoCancelamento()).isNull();
            assertThat(agendamento.getFim()).isEqualTo(LocalDateTime.of(2027, 12, 10, 8, 15));
        }
    }

    @Nested
    class TransicoesPermitidas {

        @Test
        void agendadoParaConfirmado() {
            Agendamento agendamento = em(AGENDADO);

            agendamento.alterarStatus(CONFIRMADO, null);

            assertThat(agendamento.getStatus()).isEqualTo(CONFIRMADO);
            assertThat(agendamento.getMotivoCancelamento()).isNull();
        }

        @Test
        void agendadoParaCanceladoGravaOMotivoSemEspacosNasPontas() {
            Agendamento agendamento = em(AGENDADO);

            agendamento.alterarStatus(CANCELADO, "  Paciente desmarcou  ");

            assertThat(agendamento.getStatus()).isEqualTo(CANCELADO);
            assertThat(agendamento.getMotivoCancelamento()).isEqualTo("Paciente desmarcou");
        }

        @Test
        void confirmadoParaRealizado() {
            Agendamento agendamento = em(CONFIRMADO);

            agendamento.alterarStatus(REALIZADO, null);

            assertThat(agendamento.getStatus()).isEqualTo(REALIZADO);
        }

        @Test
        void confirmadoParaCancelado() {
            Agendamento agendamento = em(CONFIRMADO);

            agendamento.alterarStatus(CANCELADO, "Equipamento em manutenção");

            assertThat(agendamento.getStatus()).isEqualTo(CANCELADO);
            assertThat(agendamento.getMotivoCancelamento()).isEqualTo("Equipamento em manutenção");
        }

        @Test
        void motivoEmBrancoForaDoCancelamentoEIgnorado() {
            Agendamento agendamento = em(AGENDADO);

            agendamento.alterarStatus(CONFIRMADO, "   ");

            assertThat(agendamento.getStatus()).isEqualTo(CONFIRMADO);
            assertThat(agendamento.getMotivoCancelamento()).isNull();
        }
    }

    @Nested
    class TransicoesRecusadas {

        @Test
        void agendadoParaRealizado() {
            assertRecusa(em(AGENDADO), REALIZADO, null, "TRANSICAO_INVALIDA",
                    "Transição de status inválida: AGENDADO -> REALIZADO. "
                            + "A partir de AGENDADO são permitidos: CONFIRMADO, CANCELADO.");
        }

        @Test
        void paraOMesmoStatus() {
            assertRecusa(em(AGENDADO), AGENDADO, null, "TRANSICAO_INVALIDA",
                    "Transição de status inválida: AGENDADO -> AGENDADO. "
                            + "A partir de AGENDADO são permitidos: CONFIRMADO, CANCELADO.");
            assertRecusa(em(CONFIRMADO), CONFIRMADO, null, "TRANSICAO_INVALIDA",
                    "Transição de status inválida: CONFIRMADO -> CONFIRMADO. "
                            + "A partir de CONFIRMADO são permitidos: REALIZADO, CANCELADO.");
        }

        @Test
        void confirmadoDeVoltaParaAgendado() {
            assertRecusa(em(CONFIRMADO), AGENDADO, null, "TRANSICAO_INVALIDA",
                    "Transição de status inválida: CONFIRMADO -> AGENDADO. "
                            + "A partir de CONFIRMADO são permitidos: REALIZADO, CANCELADO.");
        }

        @Test
        void canceladoEFinal() {
            // Cenário 10: a mensagem diz que CANCELADO é final, e não só "transição inválida".
            assertRecusa(em(CANCELADO), CONFIRMADO, null, "STATUS_FINAL",
                    "Não é possível alterar o status: CANCELADO é um status final.");
        }

        @Test
        void realizadoEFinalMesmoParaCancelarComMotivo() {
            assertRecusa(em(REALIZADO), CANCELADO, "Paciente faltou", "STATUS_FINAL",
                    "Não é possível alterar o status: REALIZADO é um status final.");
        }

        @ParameterizedTest
        @NullAndEmptySource
        @ValueSource(strings = { "   " })
        void cancelarSemMotivo(String motivo) {
            // Cenário 11.
            assertRecusa(em(AGENDADO), CANCELADO, motivo, "MOTIVO_OBRIGATORIO", "O cancelamento exige um motivo.");
        }

        @Test
        void motivoInformadoForaDoCancelamento() {
            assertRecusa(em(AGENDADO), CONFIRMADO, "Não deveria ter motivo", "MOTIVO_NAO_PERMITIDO",
                    "O motivo só pode ser informado ao cancelar.");
        }

        @Test
        void statusNuloEErroDeProgramacao() {
            Agendamento agendamento = em(AGENDADO);

            assertThatThrownBy(() -> agendamento.alterarStatus(null, null))
                    .isInstanceOf(IllegalArgumentException.class);
            assertThat(agendamento.getStatus()).isEqualTo(AGENDADO);
        }

        /** Confere código e mensagem, e que nada mudou no agendamento depois da recusa. */
        private void assertRecusa(Agendamento agendamento, StatusAgendamento novo, String motivo,
                String codigo, String mensagem) {
            StatusAgendamento statusAntes = agendamento.getStatus();
            String motivoAntes = agendamento.getMotivoCancelamento();

            assertThatThrownBy(() -> agendamento.alterarStatus(novo, motivo))
                    .isInstanceOf(RegraNegocioException.class)
                    .hasMessage(mensagem)
                    .extracting("codigo").isEqualTo(codigo);

            assertThat(agendamento.getStatus()).isEqualTo(statusAntes);
            assertThat(agendamento.getMotivoCancelamento()).isEqualTo(motivoAntes);
        }
    }

    // ---------------------------------------------------------------------------------------------

    private static Agendamento novoAgendamento() {
        Paciente paciente = new Paciente("Ana Paula Rocha", "52998224725", LocalDate.of(1988, 3, 14), null, null);
        Sala sala = new Sala("Sala RX 1", true);
        TipoExame tipoExame = new TipoExame("Raio-X de tórax", 15);
        return Agendamento.agendar(paciente, sala, tipoExame, LocalDateTime.of(2027, 12, 10, 8, 0));
    }

    /** Leva um agendamento novo até o status pedido usando só transições válidas. */
    private static Agendamento em(StatusAgendamento status) {
        Agendamento agendamento = novoAgendamento();
        switch (status) {
            case AGENDADO -> { }
            case CONFIRMADO -> agendamento.alterarStatus(CONFIRMADO, null);
            case REALIZADO -> {
                agendamento.alterarStatus(CONFIRMADO, null);
                agendamento.alterarStatus(REALIZADO, null);
            }
            case CANCELADO -> agendamento.alterarStatus(CANCELADO, "Paciente pediu para remarcar");
        }
        return agendamento;
    }
}
