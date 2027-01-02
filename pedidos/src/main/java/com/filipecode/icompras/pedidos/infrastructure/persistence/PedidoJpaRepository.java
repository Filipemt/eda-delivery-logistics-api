package com.filipecode.icompras.pedidos.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PedidoJpaRepository extends JpaRepository<PedidoJpaEntity, Long> {
    Optional<PedidoJpaEntity> findByCodigoAndChavePagamento(Long codigo, String chavePagamento);
}
