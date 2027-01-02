package com.filipecode.icompras.faturamento.domain;

import java.math.BigDecimal;
import java.util.List;

public record Pedido(
        Long codigo, Cliente cliente, String data, BigDecimal total, List<ItemPedido> itens) {

    public String nomeArquivoNotaFiscal() {
        return String.format("notafiscal_pedido_%d.pdf", codigo);
    }
}
