package com.filipecode.icompras.clientes.domain;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class Cliente {

    private static final int TAMANHO_MAXIMO_NOME = 150;
    private static final int TAMANHO_MAXIMO_LOGRADOURO = 100;
    private static final int TAMANHO_MAXIMO_NUMERO = 10;
    private static final int TAMANHO_MAXIMO_BAIRRO = 100;
    private static final int TAMANHO_MAXIMO_EMAIL = 150;
    private static final int TAMANHO_MAXIMO_TELEFONE = 20;

    private final Long codigo;
    private String nome;
    private Cpf cpf;
    private String logradouro;
    private String numero;
    private String bairro;
    private String email;
    private String telefone;
    private boolean ativo;

    public Cliente(String nome, String cpf, String logradouro, String numero, String bairro, String email, String telefone) {
        this.codigo = null;
        this.ativo = true;
        atualizarDados(nome, cpf, logradouro, numero, bairro, email, telefone);
    }

    /** Recria um cliente já gravado, sem validar: o banco pode conter CPF inválido e nome em branco. */
    public static Cliente reconstituir(Long codigo, String nome, Cpf cpf, String logradouro, String numero,
                                       String bairro, String email, String telefone, boolean ativo) {
        return new Cliente(codigo, nome, cpf, logradouro, numero, bairro, email, telefone, ativo);
    }

    public void atualizarDados(String nome, String cpf, String logradouro, String numero, String bairro, String email, String telefone) {
        // isBlank é o mesmo critério do @NotBlank do Hibernate Validator.
        if (nome == null || nome.isBlank()) {
            throw new IllegalArgumentException("Nome é obrigatório");
        }
        if (cpf == null || cpf.isBlank()) {
            throw new IllegalArgumentException("CPF é obrigatório");
        }
        validar(nome, cpf, logradouro, numero, bairro, email, telefone);
        this.nome = nome;
        this.cpf = Cpf.of(cpf);
        this.logradouro = logradouro;
        this.numero = numero;
        this.bairro = bairro;
        this.email = email;
        this.telefone = telefone;
    }

    public void atualizarDadosParciais(String nome, String cpf, String logradouro, String numero, String bairro, String email, String telefone) {
        // Nome em branco é aceito aqui: é o comportamento atual do PATCH.
        validar(nome, cpf, logradouro, numero, bairro, email, telefone);
        if (nome != null) {
            this.nome = nome;
        }
        if (cpf != null) {
            this.cpf = Cpf.of(cpf);
        }
        if (logradouro != null) {
            this.logradouro = logradouro;
        }
        if (numero != null) {
            this.numero = numero;
        }
        if (bairro != null) {
            this.bairro = bairro;
        }
        if (email != null) {
            this.email = email;
        }
        if (telefone != null) {
            this.telefone = telefone;
        }
    }

    public void desativar() {
        this.ativo = false;
    }

    /** Valida apenas os campos informados. */
    private static void validar(String nome, String cpf, String logradouro, String numero, String bairro, String email, String telefone) {
        validarTamanho(nome, TAMANHO_MAXIMO_NOME, "Nome");
        if (cpf != null && !Cpf.isValido(cpf)) {
            throw new IllegalArgumentException("CPF inválido");
        }
        validarTamanho(logradouro, TAMANHO_MAXIMO_LOGRADOURO, "Logradouro");
        validarTamanho(numero, TAMANHO_MAXIMO_NUMERO, "Número");
        validarTamanho(bairro, TAMANHO_MAXIMO_BAIRRO, "Bairro");
        if (email != null && !FormatoEmail.isValido(email)) {
            throw new IllegalArgumentException("E-mail inválido");
        }
        validarTamanho(email, TAMANHO_MAXIMO_EMAIL, "E-mail");
        validarTamanho(telefone, TAMANHO_MAXIMO_TELEFONE, "Telefone");
    }

    private static void validarTamanho(String valor, int maximo, String campo) {
        if (valor != null && valor.length() > maximo) {
            throw new IllegalArgumentException(campo + " deve ter no máximo " + maximo + " caracteres");
        }
    }
}
