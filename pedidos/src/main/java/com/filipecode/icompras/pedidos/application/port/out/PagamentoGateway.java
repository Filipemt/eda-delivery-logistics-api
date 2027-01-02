package com.filipecode.icompras.pedidos.application.port.out;

import com.filipecode.icompras.pedidos.domain.Pedido;

public interface PagamentoGateway {

    /** Devolve a chave que identifica a solicitação no retorno do pagamento. */
    String solicitarPagamento(Pedido pedido);
}
