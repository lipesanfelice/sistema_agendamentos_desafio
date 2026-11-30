package br.com.agendaexames.exception;

/**
 * O pedido é bem formado, mas viola uma regra de negócio (sala inativa, agendamento no passado,
 * transição de status inválida, cancelamento sem motivo). Vira HTTP 422.
 */
public final class RegraNegocioException extends NegocioException {

    public RegraNegocioException(String codigo, String mensagem) {
        super(codigo, mensagem);
    }
}
