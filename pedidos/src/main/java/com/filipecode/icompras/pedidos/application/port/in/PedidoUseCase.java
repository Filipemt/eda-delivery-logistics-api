package com.filipecode.icompras.pedidos.application.port.in;

import com.filipecode.icompras.pedidos.domain.Pedido;
import com.filipecode.icompras.pedidos.domain.StatusPedido;
import com.filipecode.icompras.pedidos.domain.TipoPagamento;

import java.util.Optional;

public interface PedidoUseCase {

    Pedido criarPedido(Pedido pedido);

    Optional<Pedido> carregarDadosCompletosPedido(Long codigoPedido);

    void adicionarNovoPagamento(Long codigoPedido, String dadosCartao, TipoPagamento tipoPagamento);

    void atualizarStatusPagamento(Long codigoPedido, String chavePagamento, boolean sucesso, String observacoes);

    void atualizarStatus(Long codigoPedido, StatusPedido status, String urlNotaFiscal, String codigoRastreio);
}
