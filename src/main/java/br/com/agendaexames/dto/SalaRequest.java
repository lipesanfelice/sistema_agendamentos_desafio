package br.com.agendaexames.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Dados para cadastrar uma sala.")
public record SalaRequest(

        @Schema(description = "Nome único, sem diferenciar maiúsculas/minúsculas e sem os espaços das pontas.",
                example = "Sala RM 1", maxLength = 100)
        @NotBlank(message = "O nome é obrigatório.")
        @Size(max = 100, message = "O nome deve ter no máximo 100 caracteres.")
        String nome,

        @Schema(description = "Se a sala está ativa. Opcional: se omitido, vale true. Sala inativa não recebe agendamentos.",
                example = "true", defaultValue = "true")
        Boolean ativa) {
}
