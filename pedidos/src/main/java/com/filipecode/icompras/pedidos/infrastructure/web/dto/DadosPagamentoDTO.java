package com.filipecode.icompras.pedidos.infrastructure.web.dto;

import com.filipecode.icompras.pedidos.domain.TipoPagamento;

public record DadosPagamentoDTO(String dados, TipoPagamento tipoPagamento) {
}
