package com.filipecode.icompras.produtos.domain;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.math.BigDecimal;

@Getter
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class Produto {

    private final Long codigo;
    private String nome;
    private BigDecimal valorUnitario;
    private boolean ativo;

    public Produto(String nome, BigDecimal valorUnitario) {
        this(null, nome, valorUnitario, true);
    }

    public static Produto reconstituir(Long codigo, String nome, BigDecimal valorUnitario, boolean ativo) {
        return new Produto(codigo, nome, valorUnitario, ativo);
    }

    public void atualizarDados(String nome, BigDecimal valorUnitario) {
        this.nome = nome;
        this.valorUnitario = valorUnitario;
    }

    public void atualizarDadosParciais(String nome, BigDecimal valorUnitario) {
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
}
