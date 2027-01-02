package com.filipecode.icompras.clientes.infrastructure.persistence;

import com.filipecode.icompras.clientes.domain.Cpf;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

public final class ClienteSpecification {

    private ClienteSpecification() {
    }

    public static Specification<ClienteJpaEntity> comFiltros(String nome, String cpf, String email) {
        Specification<ClienteJpaEntity> spec = clienteAtivo();

        if (StringUtils.hasText(nome)) {
            spec = spec.and(nomeContem(nome));
        }
        if (StringUtils.hasText(cpf)) {
            spec = spec.and(cpfIgual(cpf));
        }
        if (StringUtils.hasText(email)) {
            spec = spec.and(emailContem(email));
        }
        return spec;
    }

    public static Specification<ClienteJpaEntity> clienteAtivo() {
        return (root, query, criteriaBuilder) ->
                criteriaBuilder.isTrue(root.get("ativo"));
    }

    public static Specification<ClienteJpaEntity> nomeContem(String nome) {
        return (root, query, criteriaBuilder) ->
                criteriaBuilder.like(criteriaBuilder.lower(root.get("nome")), "%" + nome.toLowerCase() + "%");
    }

    public static Specification<ClienteJpaEntity> cpfIgual(String cpf) {
        Cpf cpfValor = Cpf.of(cpf);
        return (root, query, criteriaBuilder) ->
                criteriaBuilder.equal(root.get("cpf"), cpfValor);
    }

    public static Specification<ClienteJpaEntity> emailContem(String email) {
        return (root, query, criteriaBuilder) ->
                criteriaBuilder.like(criteriaBuilder.lower(root.get("email")), "%" + email.toLowerCase() + "%");
    }
}
