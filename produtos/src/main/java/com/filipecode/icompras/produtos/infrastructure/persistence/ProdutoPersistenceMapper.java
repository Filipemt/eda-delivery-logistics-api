package com.filipecode.icompras.produtos.infrastructure.persistence;

import com.filipecode.icompras.produtos.domain.Produto;
import org.springframework.stereotype.Component;

@Component
public class ProdutoPersistenceMapper {

    public ProdutoJpaEntity toEntity(Produto produto) {
        ProdutoJpaEntity entity = new ProdutoJpaEntity();
        entity.setCodigo(produto.getCodigo());
        entity.setNome(produto.getNome());
        entity.setValorUnitario(produto.getValorUnitario());
        entity.setAtivo(produto.isAtivo());
        return entity;
    }

    public Produto toDomain(ProdutoJpaEntity entity) {
        return Produto.reconstituir(entity.getCodigo(), entity.getNome(), entity.getValorUnitario(), entity.getAtivo());
    }
}
