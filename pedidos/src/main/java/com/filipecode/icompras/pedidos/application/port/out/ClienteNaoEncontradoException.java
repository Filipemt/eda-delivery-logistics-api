package com.filipecode.icompras.pedidos.application.port.out;

public class ClienteNaoEncontradoException extends RuntimeException {

    public ClienteNaoEncontradoException(Throwable causa) {
        super(causa.getMessage(), causa);
    }
}
