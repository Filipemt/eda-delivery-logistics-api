package com.filipecode.icompras.clientes.infrastructure.persistence;

import com.filipecode.icompras.clientes.domain.Cliente;
import org.springframework.stereotype.Component;

@Component
public class ClientePersistenceMapper {

    public ClienteJpaEntity toEntity(Cliente cliente) {
        ClienteJpaEntity entity = new ClienteJpaEntity();
        entity.setCodigo(cliente.getCodigo());
        entity.setNome(cliente.getNome());
        entity.setCpf(cliente.getCpf());
        entity.setLogradouro(cliente.getLogradouro());
        entity.setNumero(cliente.getNumero());
        entity.setBairro(cliente.getBairro());
        entity.setEmail(cliente.getEmail());
        entity.setTelefone(cliente.getTelefone());
        entity.setAtivo(cliente.isAtivo());
        return entity;
    }

    public Cliente toDomain(ClienteJpaEntity entity) {
        return Cliente.reconstituir(entity.getCodigo(), entity.getNome(), entity.getCpf(), entity.getLogradouro(),
                entity.getNumero(), entity.getBairro(), entity.getEmail(), entity.getTelefone(), entity.getAtivo());
    }
}
