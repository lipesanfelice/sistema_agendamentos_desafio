package br.com.agendaexames.exception;

/**
 * Base das exceções de negócio. O "codigo" (ex.: SALA_INATIVA) identifica o erro para quem consome a API;
 * a mensagem é o texto em português que vai no "detail" da resposta.
 *
 * É sealed: só as três filhas abaixo existem, e o GlobalExceptionHandler mapeia cada uma para um status HTTP
 * com um switch que o compilador garante ser completo.
 */
public abstract sealed class NegocioException extends RuntimeException
        permits RecursoNaoEncontradoException, ConflitoException, RegraNegocioException {

    private final String codigo;

    protected NegocioException(String codigo, String mensagem) {
        super(mensagem);
        this.codigo = codigo;
    }

    public String getCodigo() {
        return codigo;
    }
}
