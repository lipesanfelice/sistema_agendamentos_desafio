package br.com.agendaexames.domain;

/**
 * Regras de CPF: normalização (tirar a máscara) e validação pelos dígitos verificadores.
 * Classe utilitária, sem estado.
 */
public final class Cpf {

    private Cpf() {
    }

    /**
     * Remove a máscara (pontos e hífen): "168.995.350-09" -> "16899535009".
     * Qualquer outro caractere é mantido, para que isValido o recuse (ex.: letras, espaços, barras).
     */
    public static String normalizar(String valor) {
        if (valor == null) {
            return null;
        }
        return valor.replace(".", "").replace("-", "");
    }

    public static boolean isValido(String valor) {
        String cpf = normalizar(valor);

        // Exatamente 11 caracteres, todos dígitos.
        if (cpf == null || !cpf.matches("\\d{11}")) {
            return false;
        }

        // CPFs com todos os dígitos iguais (000.000.000-00, 111.111.111-11...) passam na conta
        // dos dígitos verificadores, mas não são válidos.
        if (cpf.chars().distinct().count() == 1) {
            return false;
        }

        // 1º dígito verificador: calculado sobre os 9 primeiros dígitos, com pesos de 10 a 2.
        // 2º dígito verificador: calculado sobre os 10 primeiros (já com o 1º DV), com pesos de 11 a 2.
        int primeiroDv = calcularDigito(cpf, 9);
        int segundoDv = calcularDigito(cpf, 10);

        return primeiroDv == digito(cpf, 9) && segundoDv == digito(cpf, 10);
    }

    /**
     * Soma cada um dos "quantidade" primeiros dígitos multiplicado pelo seu peso (o peso começa em
     * quantidade + 1 e desce até 2). O dígito é (soma * 10) % 11; se der 10, vira 0.
     */
    private static int calcularDigito(String cpf, int quantidade) {
        int soma = 0;
        int peso = quantidade + 1;
        for (int i = 0; i < quantidade; i++) {
            soma += digito(cpf, i) * peso;
            peso--;
        }
        int resto = (soma * 10) % 11;
        return resto == 10 ? 0 : resto;
    }

    private static int digito(String cpf, int posicao) {
        return cpf.charAt(posicao) - '0';
    }
}
