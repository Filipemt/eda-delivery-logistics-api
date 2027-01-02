package com.filipecode.icompras.pedidos.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ItemPedidoJpaRepository extends JpaRepository<ItemPedidoJpaEntity, Long> {
    List<ItemPedidoJpaEntity> findByPedido(PedidoJpaEntity pedido);
}
