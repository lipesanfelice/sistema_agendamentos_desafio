package br.com.agendaexames.domain;

/**
 * Status possíveis de um agendamento. Os valores são gravados como texto (EnumType.STRING),
 * batendo com a CHECK ck_agendamento_status do banco.
 */
public enum StatusAgendamento {
    AGENDADO,
    CONFIRMADO,
    REALIZADO,
    CANCELADO
}
