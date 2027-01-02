package com.filipecode.icompras.pedidos.infrastructure.web;

import com.filipecode.icompras.pedidos.domain.DadosPagamento;
import com.filipecode.icompras.pedidos.domain.ItemPedido;
import com.filipecode.icompras.pedidos.domain.Pedido;
import com.filipecode.icompras.pedidos.infrastructure.web.dto.DadosPagamentoDTO;
import com.filipecode.icompras.pedidos.infrastructure.web.dto.NovoPedidoDTO;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
public class PedidoWebMapper {

    public Pedido toDomain(NovoPedidoDTO dto) {
        var itens = dto.itens().stream()
                .map(item -> new ItemPedido(item.codigoProduto(), item.quantidade(), item.valorUnitario()))
                .toList();

        return Pedido.criar(dto.codigoCliente(), itens, toDomain(dto.dadosPagamento()), LocalDateTime.now());
    }

    private DadosPagamento toDomain(DadosPagamentoDTO dto) {
        return dto == null ? null : new DadosPagamento(dto.dados(), dto.tipoPagamento());
    }
}
