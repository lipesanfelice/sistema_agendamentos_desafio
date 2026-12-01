package br.com.agendaexames.dto;

import java.time.LocalDate;

import io.swagger.v3.oas.annotations.media.Schema;

/** Os opcionais (telefone, email) saem como null no JSON, e não omitidos, como no exemplo do enunciado. */
@Schema(description = "Paciente cadastrado.")
public record PacienteResponse(
        @Schema(example = "5") Long id,
        @Schema(example = "Elisa Martins Costa") String nome,
        @Schema(description = "Só os números.", example = "90512738602") String cpf,
        @Schema(example = "1990-05-05") LocalDate dataNascimento,
        @Schema(nullable = true, example = "(11) 90000-0005") String telefone,
        @Schema(nullable = true, example = "null") String email) {
}
