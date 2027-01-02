package com.filipecode.icompras.faturamento.infrastructure.kafka.dto;

import com.filipecode.icompras.faturamento.domain.StatusPedido;

public record AtualizacaoStatusPedidoDTO(
        Long codigo, StatusPedido statusPedido, String urlNotaFiscal) {
}
