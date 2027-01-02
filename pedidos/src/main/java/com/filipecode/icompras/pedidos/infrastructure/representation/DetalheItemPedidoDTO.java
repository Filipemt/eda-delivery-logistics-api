package com.filipecode.icompras.pedidos.infrastructure.representation;

import java.math.BigDecimal;

public record DetalheItemPedidoDTO(
        Long codigoProduto, String nome, Integer quantidade, BigDecimal valorUnitario, BigDecimal total
) {
}
