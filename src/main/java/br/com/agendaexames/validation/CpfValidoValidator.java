package br.com.agendaexames.validation;

import br.com.agendaexames.domain.Cpf;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class CpfValidoValidator implements ConstraintValidator<CpfValido, String> {

    @Override
    public boolean isValid(String valor, ConstraintValidatorContext context) {
        // Nulo ou em branco é responsabilidade do @NotBlank. Se recusássemos aqui também,
        // o campo vazio teria duas mensagens ("O CPF é obrigatório." e "CPF inválido.").
        if (valor == null || valor.isBlank()) {
            return true;
        }
        return Cpf.isValido(valor);
    }
}
