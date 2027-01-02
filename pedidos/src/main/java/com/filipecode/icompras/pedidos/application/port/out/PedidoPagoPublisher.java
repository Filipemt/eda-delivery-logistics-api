package com.filipecode.icompras.pedidos.application.port.out;

import com.filipecode.icompras.pedidos.domain.Pedido;

public interface PedidoPagoPublisher {

    void publicar(Pedido pedido);
}
