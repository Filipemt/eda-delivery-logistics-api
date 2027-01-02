package com.filipecode.icompras.pedidos.domain;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.math.BigDecimal;

@Getter
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class ItemPedido {

    private final Long codigo;
    private final Long codigoProduto;
    private final Integer quantidade;
    private final BigDecimal valorUnitario;
    private String nome;

    public ItemPedido(Long codigoProduto, Integer quantidade, BigDecimal valorUnitario) {
        this(null, codigoProduto, quantidade, valorUnitario, null);
    }

    public static ItemPedido reconstituir(Long codigo, Long codigoProduto, Integer quantidade, BigDecimal valorUnitario) {
        return new ItemPedido(codigo, codigoProduto, quantidade, valorUnitario, null);
    }

    public BigDecimal getTotal() {
        return valorUnitario.multiply(BigDecimal.valueOf(quantidade));
    }

    public void identificarProduto(String nome) {
        this.nome = nome;
    }
}
