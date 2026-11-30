package br.com.agendaexames.exception;

/** O recurso pedido não existe. Vira HTTP 404. */
public final class RecursoNaoEncontradoException extends NegocioException {

    public RecursoNaoEncontradoException(String codigo, String mensagem) {
        super(codigo, mensagem);
    }

    // Fábricas por recurso: cada uma já traz o código e a concordância de gênero certa
    // ("Paciente 99 não encontrado." / "Sala 9 não encontrada.").

    public static RecursoNaoEncontradoException paciente(Long id) {
        return new RecursoNaoEncontradoException("PACIENTE_NAO_ENCONTRADO", "Paciente " + id + " não encontrado.");
    }

    public static RecursoNaoEncontradoException sala(Long id) {
        return new RecursoNaoEncontradoException("SALA_NAO_ENCONTRADA", "Sala " + id + " não encontrada.");
    }

    public static RecursoNaoEncontradoException tipoExame(Long id) {
        return new RecursoNaoEncontradoException("TIPO_EXAME_NAO_ENCONTRADO", "Tipo de exame " + id + " não encontrado.");
    }

    public static RecursoNaoEncontradoException agendamento(Long id) {
        return new RecursoNaoEncontradoException("AGENDAMENTO_NAO_ENCONTRADO", "Agendamento " + id + " não encontrado.");
    }
}
