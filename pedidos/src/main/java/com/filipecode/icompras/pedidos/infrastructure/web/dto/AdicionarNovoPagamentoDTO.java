package com.filipecode.icompras.pedidos.infrastructure.web.dto;

import com.filipecode.icompras.pedidos.domain.TipoPagamento;

public record AdicionarNovoPagamentoDTO(
        Long codigoPedido,
        String dadosCartao,
        TipoPagamento tipoPagamento
) {
}
