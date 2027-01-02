package com.filipecode.icompras.produtos.infrastructure.web.dto;

import java.math.BigDecimal;

public record ProdutoResponse(
        Long codigo,
        String nome,
        BigDecimal valorUnitario
) {
}
