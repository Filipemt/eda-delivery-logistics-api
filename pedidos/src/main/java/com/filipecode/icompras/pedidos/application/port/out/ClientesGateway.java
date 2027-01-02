package com.filipecode.icompras.pedidos.application.port.out;

import com.filipecode.icompras.pedidos.domain.DadosCliente;

public interface ClientesGateway {

    /** Devolve nulo se o serviço responder sem corpo. */
    DadosCliente obterDados(Long codigoCliente);
}
