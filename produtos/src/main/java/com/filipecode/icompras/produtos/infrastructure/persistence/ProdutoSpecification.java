package com.filipecode.icompras.produtos.infrastructure.persistence;

import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

public final class ProdutoSpecification {

    private ProdutoSpecification() {
    }

    public static Specification<ProdutoJpaEntity> comFiltros(String nome) {
        Specification<ProdutoJpaEntity> spec = produtoAtivo();

        if (StringUtils.hasText(nome)) {
            spec = spec.and(nomeContem(nome));
        }
        return spec;
    }

    public static Specification<ProdutoJpaEntity> produtoAtivo() {
        return (root, query, criteriaBuilder) ->
                criteriaBuilder.isTrue(root.get("ativo"));
    }

    public static Specification<ProdutoJpaEntity> nomeContem(String nome) {
        return (root, query, criteriaBuilder) ->
                criteriaBuilder.like(criteriaBuilder.lower(root.get("nome")), "%" + nome.toLowerCase() + "%");
    }
}
