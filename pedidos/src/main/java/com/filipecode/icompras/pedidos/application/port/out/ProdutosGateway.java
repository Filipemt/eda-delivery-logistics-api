package com.filipecode.icompras.pedidos.application.port.out;

public interface ProdutosGateway {

    /** Devolve nulo se o serviço responder sem corpo. */
    ProdutoCadastrado obterDados(Long codigoProduto);
}
