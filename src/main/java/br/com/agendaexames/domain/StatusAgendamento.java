package br.com.agendaexames.domain;

import java.util.EnumSet;
import java.util.Set;

/**
 * Status do agendamento e a máquina de estados:
 *   AGENDADO   -> CONFIRMADO, CANCELADO
 *   CONFIRMADO -> REALIZADO, CANCELADO
 *   REALIZADO e CANCELADO são finais (sem saída).
 *
 * Os destinos ficam num switch dentro do método, e não num campo preenchido pelo construtor:
 * o construtor de AGENDADO não poderia citar CONFIRMADO, que ainda não foi criado (referência
 * adiantada a uma constante do próprio enum). O switch é avaliado só quando chamado, sem esse problema,
 * e por não ter "default" o compilador obriga a tratar qualquer status novo que venha a ser criado.
 *
 * Os valores são gravados como texto (EnumType.STRING), batendo com a CHECK ck_agendamento_status do banco.
 */
public enum StatusAgendamento {
    AGENDADO,
    CONFIRMADO,
    REALIZADO,
    CANCELADO;

    /**
     * Destinos permitidos a partir deste status. EnumSet mantém a ordem de declaração do enum
     * (usada nas mensagens de erro). Cada chamada devolve um conjunto novo, então alterá-lo não afeta a regra.
     */
    public Set<StatusAgendamento> transicoesPermitidas() {
        return switch (this) {
            case AGENDADO -> EnumSet.of(CONFIRMADO, CANCELADO);
            case CONFIRMADO -> EnumSet.of(REALIZADO, CANCELADO);
            case REALIZADO, CANCELADO -> EnumSet.noneOf(StatusAgendamento.class);
        };
    }

    public boolean podeTransicionarPara(StatusAgendamento destino) {
        return transicoesPermitidas().contains(destino);
    }

    /** Final = não há transição possível a partir dele. */
    public boolean isFinal() {
        return transicoesPermitidas().isEmpty();
    }
}
