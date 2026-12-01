package br.com.agendaexames.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** "ativa" é opcional: se omitida, a sala nasce ativa. */
public record SalaRequest(

        @NotBlank(message = "O nome é obrigatório.")
        @Size(max = 100, message = "O nome deve ter no máximo 100 caracteres.")
        String nome,

        Boolean ativa) {
}
