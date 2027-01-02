package com.filipecode.icompras.logistica.infrastructure.messaging.dto;

import com.filipecode.icompras.logistica.domain.StatusPedido;

public record AtualizacaoFaturamentoDTO(
        Long codigo, StatusPedido statusPedido, String urlNotaFiscal, String codigoRastreio) {
}
