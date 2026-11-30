package br.com.agendaexames.exception;

/** Um item da lista "erros" das respostas de validação: o campo (ou parâmetro) e o que está errado nele. */
public record ErroCampo(String campo, String mensagem) {
}
