package com.filipecode.icompras.faturamento.infrastructure.kafka;

import com.filipecode.icompras.faturamento.domain.Cliente;
import com.filipecode.icompras.faturamento.domain.ItemPedido;
import com.filipecode.icompras.faturamento.domain.Pedido;
import com.filipecode.icompras.faturamento.infrastructure.kafka.dto.DetalheItemPedidoDTO;
import com.filipecode.icompras.faturamento.infrastructure.kafka.dto.DetalhePedidoDTO;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class PedidoKafkaMapper {

    public Pedido map(DetalhePedidoDTO detalhePedidoDTO) {
        Cliente cliente = new Cliente(
                detalhePedidoDTO.nome(),
                detalhePedidoDTO.cpf(),
                detalhePedidoDTO.logradouro(),
                detalhePedidoDTO.numero(),
                detalhePedidoDTO.bairro(),
                detalhePedidoDTO.email(),
                detalhePedidoDTO.telefone()
        );

        List<ItemPedido> itens = detalhePedidoDTO.itens().stream()
                .map(this::mapItem)
                .toList();

        return new Pedido(
                detalhePedidoDTO.codigo(),
                cliente,
                detalhePedidoDTO.dataPedido(),
                detalhePedidoDTO.total(),
                itens
        );
    }

    private ItemPedido mapItem(DetalheItemPedidoDTO detalheItemPedidoDTO) {
        return new ItemPedido(
                detalheItemPedidoDTO.codigoProduto(),
                detalheItemPedidoDTO.nome(),
                detalheItemPedidoDTO.quantidade(),
                detalheItemPedidoDTO.valorUnitario(),
                detalheItemPedidoDTO.total()
        );
    }
}
