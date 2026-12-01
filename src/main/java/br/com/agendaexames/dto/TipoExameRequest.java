package br.com.agendaexames.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

@Schema(description = "Dados para cadastrar um tipo de exame.")
public record TipoExameRequest(

        @Schema(description = "Nome do exame.", example = "Ressonância de joelho", maxLength = 150)
        @NotBlank(message = "O nome é obrigatório.")
        @Size(max = 150, message = "O nome deve ter no máximo 150 caracteres.")
        String nome,

        @Schema(description = "Duração em minutos, maior que zero. Define o fim de cada agendamento.", example = "40")
        @NotNull(message = "A duração é obrigatória.")
        @Positive(message = "A duração deve ser maior que zero.")
        Integer duracaoMinutos) {
}
