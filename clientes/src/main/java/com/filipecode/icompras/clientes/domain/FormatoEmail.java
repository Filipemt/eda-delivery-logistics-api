package com.filipecode.icompras.clientes.domain;

import java.net.IDN;
import java.util.regex.Pattern;

/**
 * Mesmo critério do @Email dos DTOs (Hibernate Validator 9.1.0), para o domínio não recusar nem aceitar
 * um e-mail de forma diferente da API.
 */
final class FormatoEmail {

    private static final int TAMANHO_MAXIMO_PARTE_LOCAL = 64;
    private static final int TAMANHO_MAXIMO_DOMINIO = 255;

    private static final String ATOMO_LOCAL = "[a-z0-9!#$%&'*+/=?^_`{|}~\u0080-\uFFFF-]";
    private static final String ATOMO_ENTRE_ASPAS =
            "(?:[a-z0-9!#$%&'*.(),<>\\[\\]:;  @+/=?^_`{|}~\u0080-\uFFFF-]|\\\\\\\\|\\\\\\\")";
    private static final String TRECHO_LOCAL = "(?:" + ATOMO_LOCAL + "+|\"" + ATOMO_ENTRE_ASPAS + "+\")";
    private static final Pattern PARTE_LOCAL = Pattern.compile(
            TRECHO_LOCAL + "(?:\\." + TRECHO_LOCAL + ")*", Pattern.CASE_INSENSITIVE);

    private static final String CARACTERE_DOMINIO = "[a-z\u0080-\uFFFF0-9!#$%&'*+/=?^_`{|}~]";
    private static final String ROTULO = CARACTERE_DOMINIO + "++(?:-++" + CARACTERE_DOMINIO + "++)*+";
    private static final String NOME_DOMINIO = ROTULO + "(?:\\." + ROTULO + ")*+";
    private static final String IPV4 = "[0-9]{1,3}\\.[0-9]{1,3}\\.[0-9]{1,3}\\.[0-9]{1,3}";
    private static final String IPV6 =
            "(?:(?:[0-9a-fA-F]{1,4}:){7,7}[0-9a-fA-F]{1,4}|(?:[0-9a-fA-F]{1,4}:){1,7}:|(?:[0-9a-fA-F]{1,4}:){1,6}:[0-9a-fA-F]{1,4}|(?:[0-9a-fA-F]{1,4}:){1,5}(?::[0-9a-fA-F]{1,4}){1,2}|(?:[0-9a-fA-F]{1,4}:){1,4}(?::[0-9a-fA-F]{1,4}){1,3}|(?:[0-9a-fA-F]{1,4}:){1,3}(?::[0-9a-fA-F]{1,4}){1,4}|(?:[0-9a-fA-F]{1,4}:){1,2}(?::[0-9a-fA-F]{1,4}){1,5}|[0-9a-fA-F]{1,4}:(?:(?::[0-9a-fA-F]{1,4}){1,6})|:(?:(?::[0-9a-fA-F]{1,4}){1,7}|:)|fe80:(?::[0-9a-fA-F]{0,4}){0,4}%[0-9a-zA-Z]{1,}|::(?:ffff(:0{1,4}){0,1}:){0,1}(?:(?:25[0-5]|(?:2[0-4]|1{0,1}[0-9]){0,1}[0-9])\\.){3,3}(?:25[0-5]|(?:2[0-4]|1{0,1}[0-9]){0,1}[0-9])|(?:[0-9a-fA-F]{1,4}:){1,4}:(?:(?:25[0-5]|(?:2[0-4]|1{0,1}[0-9]){0,1}[0-9])\\.){3,3}(?:25[0-5]|(?:2[0-4]|1{0,1}[0-9]){0,1}[0-9]))";
    private static final Pattern DOMINIO = Pattern.compile(
            NOME_DOMINIO + "|\\[" + IPV4 + "\\]|\\[IPv6:" + IPV6 + "\\]", Pattern.CASE_INSENSITIVE);

    private FormatoEmail() {
    }

    /** Texto vazio é aceito, como na API. */
    static boolean isValido(String email) {
        if (email.isEmpty()) {
            return true;
        }
        int arroba = email.lastIndexOf('@');
        if (arroba < 0) {
            return false;
        }
        String parteLocal = email.substring(0, arroba);
        return parteLocal.length() <= TAMANHO_MAXIMO_PARTE_LOCAL
                && PARTE_LOCAL.matcher(parteLocal).matches()
                && isDominioValido(email.substring(arroba + 1));
    }

    private static boolean isDominioValido(String dominio) {
        // IDN.toASCII descarta o ponto final, por isso ele é recusado antes.
        if (dominio.endsWith(".")) {
            return false;
        }
        try {
            return IDN.toASCII(dominio).length() <= TAMANHO_MAXIMO_DOMINIO && DOMINIO.matcher(dominio).matches();
        } catch (IllegalArgumentException e) {
            return false;
        }
    }
}
