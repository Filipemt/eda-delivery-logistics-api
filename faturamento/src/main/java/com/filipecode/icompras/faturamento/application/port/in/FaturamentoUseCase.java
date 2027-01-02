package com.filipecode.icompras.faturamento.application.port.in;

import com.filipecode.icompras.faturamento.domain.Pedido;

public interface FaturamentoUseCase {

    void faturar(Pedido pedido);
}
