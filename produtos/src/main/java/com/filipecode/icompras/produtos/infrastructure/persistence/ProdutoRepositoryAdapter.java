package com.filipecode.icompras.produtos.infrastructure.persistence;

import com.filipecode.icompras.produtos.application.port.out.ProdutoRepository;
import com.filipecode.icompras.produtos.domain.Produto;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class ProdutoRepositoryAdapter implements ProdutoRepository {

    private final ProdutoJpaRepository jpaRepository;
    private final ProdutoPersistenceMapper mapper;

    @Override
    public Produto salvar(Produto produto) {
        // Com código preenchido o save faz merge sobre a entidade já carregada na transação.
        return mapper.toDomain(jpaRepository.save(mapper.toEntity(produto)));
    }

    @Override
    public Optional<Produto> buscarAtivoPorCodigo(Long codigo) {
        return jpaRepository.findByCodigoAndAtivoTrue(codigo).map(mapper::toDomain);
    }

    @Override
    public Page<Produto> listarAtivos(String nome, Pageable pageable) {
        return jpaRepository.findAll(ProdutoSpecification.comFiltros(nome), pageable)
                .map(mapper::toDomain);
    }
}
