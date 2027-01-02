package com.filipecode.icompras.clientes.domain;

import java.util.regex.Pattern;

public record Cpf(String valor) {

    private static final String FORMATACAO = "[.\\-]";
    private static final Pattern FORMATO = Pattern.compile("[0-9]{3}\\.[0-9]{3}\\.[0-9]{3}-[0-9]{2}|[0-9]{9}-?[0-9]{2}");

    public Cpf {
        valor = normalizar(valor);
    }

    public static Cpf of(String valor) {
        if (valor == null) {
            return null;
        }
        return new Cpf(valor);
    }

    /**
     * Critério usado também pelo @CpfValido dos DTOs, igual ao do @CPF do Hibernate Validator 9.1.0.
     * Fica fora do construtor porque o banco contém CPFs inválidos (seed) e o filtro da listagem aceita
     * qualquer texto.
     */
    public static boolean isValido(String valor) {
        if (valor == null || !FORMATO.matcher(valor).matches()) {
            return false;
        }
        String digitos = normalizar(valor);
        boolean todosIguais = digitos.chars().distinct().count() == 1;
        return !todosIguais
                && calcularDigitoVerificador(digitos, 9) == digitos.charAt(9) - '0'
                && calcularDigitoVerificador(digitos, 10) == digitos.charAt(10) - '0';
    }

    private static int calcularDigitoVerificador(String digitos, int quantidade) {
        int soma = 0;
        for (int i = 0; i < quantidade; i++) {
            soma += (digitos.charAt(i) - '0') * (quantidade + 1 - i);
        }
        int digito = 11 - soma % 11;
        return digito > 9 ? 0 : digito;
    }

    private static String normalizar(String valor) {
        if (valor == null) {
            return null;
        }
        return valor.replaceAll(FORMATACAO, "");
    }
}
