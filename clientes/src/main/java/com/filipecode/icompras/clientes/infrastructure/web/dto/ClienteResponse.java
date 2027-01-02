package com.filipecode.icompras.clientes.infrastructure.web.dto;

public record ClienteResponse(
        Long codigo,
        String nome,
        String cpf,
        String logradouro,
        String numero,
        String bairro,
        String email,
        String telefone
) {
}
