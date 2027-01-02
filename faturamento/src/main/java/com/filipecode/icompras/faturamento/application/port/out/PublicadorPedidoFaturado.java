package com.filipecode.icompras.faturamento.application.port.out;

import com.filipecode.icompras.faturamento.domain.Pedido;

public interface PublicadorPedidoFaturado {

    void publicar(Pedido pedido, String urlNotaFiscal);
}
