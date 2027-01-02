package com.filipecode.icompras.pedidos.infrastructure.kafka.dto;

import com.filipecode.icompras.pedidos.domain.StatusPedido;

public record AtualizacaoStatusPedidoDTO(
        Long codigo, StatusPedido statusPedido, String urlNotaFiscal, String codigoRastreio) {
}
