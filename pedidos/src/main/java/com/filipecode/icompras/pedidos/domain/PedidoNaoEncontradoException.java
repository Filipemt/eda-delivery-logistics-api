package com.filipecode.icompras.pedidos.domain;

public class PedidoNaoEncontradoException extends RuntimeException {

    public PedidoNaoEncontradoException(Long codigo) {
        super("Pedido não encontrado para o código " + codigo);
    }
}
