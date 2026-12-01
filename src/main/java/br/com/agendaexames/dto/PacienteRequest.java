package br.com.agendaexames.dto;

import java.time.LocalDate;

import br.com.agendaexames.validation.CpfValido;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

@Schema(description = "Dados para cadastrar um paciente.")
public record PacienteRequest(

        @Schema(description = "Nome completo.", example = "Elisa Martins Costa", maxLength = 150)
        @NotBlank(message = "O nome é obrigatório.")
        @Size(max = 150, message = "O nome deve ter no máximo 150 caracteres.")
        String nome,

        @Schema(description = "CPF válido, com ou sem máscara. É gravado só com os números e deve ser único.",
                example = "905.127.386-02")
        @NotBlank(message = "O CPF é obrigatório.")
        @CpfValido
        String cpf,

        @Schema(description = "Data de nascimento (yyyy-MM-dd). Não pode estar no futuro.", example = "1990-05-05")
        @NotNull(message = "A data de nascimento é obrigatória.")
        @PastOrPresent(message = "A data de nascimento não pode estar no futuro.")
        LocalDate dataNascimento,

        @Schema(description = "Telefone (opcional, texto livre).", example = "(11) 90000-0005", maxLength = 20)
        @Size(max = 20, message = "O telefone deve ter no máximo 20 caracteres.")
        String telefone,

        @Schema(description = "E-mail (opcional).", example = "elisa.costa@exemplo.com", maxLength = 150)
        @Email(message = "O e-mail é inválido.")
        @Size(max = 150, message = "O e-mail deve ter no máximo 150 caracteres.")
        String email) {
}
