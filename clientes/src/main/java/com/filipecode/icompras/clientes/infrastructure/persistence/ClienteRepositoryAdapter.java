package com.filipecode.icompras.clientes.infrastructure.persistence;

import com.filipecode.icompras.clientes.application.port.out.ClienteRepository;
import com.filipecode.icompras.clientes.domain.Cliente;
import com.filipecode.icompras.clientes.domain.Cpf;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class ClienteRepositoryAdapter implements ClienteRepository {

    private final ClienteJpaRepository jpaRepository;
    private final ClientePersistenceMapper mapper;

    @Override
    public Cliente salvar(Cliente cliente) {
        // Com código preenchido o save faz merge sobre a entidade já carregada na transação.
        return mapper.toDomain(jpaRepository.save(mapper.toEntity(cliente)));
    }

    @Override
    public Optional<Cliente> buscarAtivoPorCodigo(Long codigo) {
        return jpaRepository.findByCodigoAndAtivoTrue(codigo).map(mapper::toDomain);
    }

    @Override
    public Page<Cliente> listarAtivos(String nome, String cpf, String email, Pageable pageable) {
        return jpaRepository.findAll(ClienteSpecification.comFiltros(nome, cpf, email), pageable)
                .map(mapper::toDomain);
    }

    @Override
    public boolean existePorCpf(Cpf cpf) {
        return jpaRepository.existsByCpf(cpf);
    }
}
