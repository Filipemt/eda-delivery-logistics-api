package com.filipecode.icompras.pedidos.application.port.out;

public class ProdutoNaoEncontradoException extends RuntimeException {

    public ProdutoNaoEncontradoException(Throwable causa) {
        super(causa.getMessage(), causa);
    }
}
