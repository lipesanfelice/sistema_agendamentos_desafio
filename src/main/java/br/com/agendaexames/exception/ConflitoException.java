package br.com.agendaexames.exception;

/**
 * A operação conflita com dados que já existem (CPF duplicado, nome de sala duplicado,
 * sobreposição de horário). Vira HTTP 409.
 */
public final class ConflitoException extends NegocioException {

    public ConflitoException(String codigo, String mensagem) {
        super(codigo, mensagem);
    }
}
