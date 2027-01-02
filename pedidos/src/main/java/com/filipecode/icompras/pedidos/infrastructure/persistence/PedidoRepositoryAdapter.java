package com.filipecode.icompras.pedidos.infrastructure.persistence;

import com.filipecode.icompras.pedidos.application.port.out.PedidoRepository;
import com.filipecode.icompras.pedidos.domain.ItemPedido;
import com.filipecode.icompras.pedidos.domain.Pedido;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class PedidoRepositoryAdapter implements PedidoRepository {

    private final PedidoJpaRepository pedidoJpaRepository;
    private final ItemPedidoJpaRepository itemPedidoJpaRepository;

    @Override
    public void salvar(Pedido pedido) {
        if (pedido.getCodigo() == null) {
            inserir(pedido);
        } else {
            atualizar(pedido);
        }
    }

    private void inserir(Pedido pedido) {
        var entity = new PedidoJpaEntity();
        entity.setCodigoCliente(pedido.getCodigoCliente());
        entity.setDataPedido(pedido.getDataPedido());
        entity.setTotal(pedido.getTotal());
        copiarDadosMutaveis(pedido, entity);
        pedidoJpaRepository.save(entity);

        pedido.definirCodigo(entity.getCodigo());
        itemPedidoJpaRepository.saveAll(pedido.getItens().stream()
                .map(item -> toEntity(item, entity))
                .toList());
    }

    // O findById devolve a entidade já carregada na requisição ou transação: o UPDATE só sai se algo mudou.
    private void atualizar(Pedido pedido) {
        var entity = pedidoJpaRepository.findById(pedido.getCodigo()).orElseThrow();
        copiarDadosMutaveis(pedido, entity);
        pedidoJpaRepository.save(entity);
    }

    @Override
    public Optional<Pedido> buscarPorCodigo(Long codigo) {
        return pedidoJpaRepository.findById(codigo).map(this::toDomain);
    }

    @Override
    public Optional<Pedido> buscarPorCodigoEChavePagamento(Long codigo, String chavePagamento) {
        return pedidoJpaRepository.findByCodigoAndChavePagamento(codigo, chavePagamento).map(this::toDomain);
    }

    @Override
    public List<ItemPedido> buscarItens(Long codigoPedido) {
        var pedido = pedidoJpaRepository.getReferenceById(codigoPedido);

        return itemPedidoJpaRepository.findByPedido(pedido).stream()
                .map(item -> ItemPedido.reconstituir(item.getCodigo(), item.getCodigoProduto(),
                        item.getQuantidade(), item.getValorUnitario()))
                .toList();
    }

    private void copiarDadosMutaveis(Pedido pedido, PedidoJpaEntity entity) {
        entity.setChavePagamento(pedido.getChavePagamento());
        entity.setObservacoes(pedido.getObservacoes());
        entity.setStatus(pedido.getStatus());
        entity.setCodigoRastreio(pedido.getCodigoRastreio());
        entity.setUrlNotaFiscal(pedido.getUrlNotaFiscal());
    }

    private Pedido toDomain(PedidoJpaEntity entity) {
        return Pedido.reconstituir(entity.getCodigo(), entity.getCodigoCliente(), entity.getDataPedido(),
                entity.getTotal(), entity.getChavePagamento(), entity.getObservacoes(), entity.getStatus(),
                entity.getCodigoRastreio(), entity.getUrlNotaFiscal());
    }

    private ItemPedidoJpaEntity toEntity(ItemPedido item, PedidoJpaEntity pedido) {
        var entity = new ItemPedidoJpaEntity();
        entity.setPedido(pedido);
        entity.setCodigoProduto(item.getCodigoProduto());
        entity.setQuantidade(item.getQuantidade());
        entity.setValorUnitario(item.getValorUnitario());

        return entity;
    }
}
