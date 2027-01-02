package com.filipecode.icompras.pedidos.application.port.out;

import com.filipecode.icompras.pedidos.domain.ItemPedido;
import com.filipecode.icompras.pedidos.domain.Pedido;

import java.util.List;
import java.util.Optional;

public interface PedidoRepository {

    /** Pedido novo é gravado com os itens e recebe o código; pedido já gravado tem só os próprios dados atualizados. */
    void salvar(Pedido pedido);

    Optional<Pedido> buscarPorCodigo(Long codigo);

    Optional<Pedido> buscarPorCodigoEChavePagamento(Long codigo, String chavePagamento);

    List<ItemPedido> buscarItens(Long codigoPedido);
}
