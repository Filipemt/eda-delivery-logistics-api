package com.filipecode.icompras.pedidos.domain;

public record DadosCliente(Long codigo, String nome, String cpf,
                           String logradouro, String numero, String bairro,
                           String email, String telefone) {
}
