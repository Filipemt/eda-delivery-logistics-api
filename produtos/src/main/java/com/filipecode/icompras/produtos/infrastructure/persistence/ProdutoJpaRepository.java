package com.filipecode.icompras.produtos.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;

public interface ProdutoJpaRepository extends JpaRepository<ProdutoJpaEntity, Long>, JpaSpecificationExecutor<ProdutoJpaEntity> {

    Optional<ProdutoJpaEntity> findByCodigoAndAtivoTrue(Long codigo);
}
