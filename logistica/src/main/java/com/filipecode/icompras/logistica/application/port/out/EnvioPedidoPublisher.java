package com.filipecode.icompras.logistica.application.port.out;

import com.filipecode.icompras.logistica.domain.EnvioPedido;

public interface EnvioPedidoPublisher {

    void publicar(EnvioPedido envioPedido);
}
