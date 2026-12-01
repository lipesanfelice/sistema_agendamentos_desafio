package br.com.agendaexames.exception;

import io.swagger.v3.oas.annotations.media.Schema;

/** Um item da lista "erros" das respostas de validação: o campo (ou parâmetro) e o que está errado nele. */
@Schema(description = "Erro de validação de um campo ou parâmetro.")
public record ErroCampo(
        @Schema(example = "cpf") String campo,
        @Schema(example = "CPF inválido.") String mensagem) {
}
