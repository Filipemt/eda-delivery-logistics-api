package com.filipecode.icompras.clientes.domain;

public class ClienteNaoEncontradoException extends RuntimeException {

    public ClienteNaoEncontradoException(Long codigo) {
        super("Cliente de código " + codigo + " não encontrado");
    }
}
