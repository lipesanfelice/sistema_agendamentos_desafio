package br.com.agendaexames.dto;

import java.time.LocalDate;

/** Os opcionais (telefone, email) saem como null no JSON, e não omitidos, como no exemplo do enunciado. */
public record PacienteResponse(
        Long id,
        String nome,
        String cpf,
        LocalDate dataNascimento,
        String telefone,
        String email) {
}
