package com.filipecode.icompras.pedidos.infrastructure.web.dto;

import java.math.BigDecimal;

public record ItemPedidoDTO(Long codigoProduto,Integer quantidade, BigDecimal valorUnitario) {
}
