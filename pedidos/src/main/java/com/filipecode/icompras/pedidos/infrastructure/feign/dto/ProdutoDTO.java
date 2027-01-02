package com.filipecode.icompras.pedidos.infrastructure.feign.dto;

import java.math.BigDecimal;

public record ProdutoDTO(Long codigo, String nome, BigDecimal valorUnitario) {
}
