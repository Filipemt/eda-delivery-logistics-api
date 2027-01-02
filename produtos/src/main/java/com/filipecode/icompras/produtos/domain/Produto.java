package com.filipecode.icompras.produtos.domain;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.math.BigDecimal;

@Getter
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class Produto {

    private static final int TAMANHO_MAXIMO_NOME = 100;

    private final Long codigo;
    private String nome;
    private BigDecimal valorUnitario;
    private boolean ativo;

    public Produto(String nome, BigDecimal valorUnitario) {
        this.codigo = null;
        this.ativo = true;
        atualizarDados(nome, valorUnitario);
    }

    /** Recria um produto já gravado, sem validar: o banco pode conter valor 0.00 ou nome em branco. */
    public static Produto reconstituir(Long codigo, String nome, BigDecimal valorUnitario, boolean ativo) {
        return new Produto(codigo, nome, valorUnitario, ativo);
    }

    public void atualizarDados(String nome, BigDecimal valorUnitario) {
        // isBlank é o mesmo critério do @NotBlank do Hibernate Validator.
        if (nome == null || nome.isBlank()) {
            throw new IllegalArgumentException("Nome é obrigatório");
        }
        if (valorUnitario == null) {
            throw new IllegalArgumentException("Valor unitário é obrigatório");
        }
        validarTamanhoDoNome(nome);
        validarValorPositivo(valorUnitario);
        this.nome = nome;
        this.valorUnitario = valorUnitario;
    }

    public void atualizarDadosParciais(String nome, BigDecimal valorUnitario) {
        // Nome em branco é aceito aqui: é o comportamento atual do PATCH.
        if (nome != null) {
            validarTamanhoDoNome(nome);
        }
        if (valorUnitario != null) {
            validarValorPositivo(valorUnitario);
        }
        if (nome != null) {
            this.nome = nome;
        }
        if (valorUnitario != null) {
            this.valorUnitario = valorUnitario;
        }
    }

    public void desativar() {
        this.ativo = false;
    }

    private static void validarTamanhoDoNome(String nome) {
        if (nome.length() > TAMANHO_MAXIMO_NOME) {
            throw new IllegalArgumentException("Nome deve ter no máximo 100 caracteres");
        }
    }

    private static void validarValorPositivo(BigDecimal valorUnitario) {
        if (valorUnitario.signum() <= 0) {
            throw new IllegalArgumentException("Valor unitário deve ser maior que zero");
        }
    }
}
