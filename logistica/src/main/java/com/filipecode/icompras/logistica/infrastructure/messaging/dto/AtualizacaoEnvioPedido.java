package com.filipecode.icompras.logistica.infrastructure.messaging.dto;

import com.filipecode.icompras.logistica.domain.StatusPedido;

public record AtualizacaoEnvioPedido(
        Long codigo, StatusPedido statusPedido, String codigoRastreio) {
}
