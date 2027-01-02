package com.filipecode.icompras.pedidos.application;

import com.filipecode.icompras.pedidos.application.port.in.PedidoUseCase;
import com.filipecode.icompras.pedidos.application.port.out.ClientesGateway;
import com.filipecode.icompras.pedidos.application.port.out.PagamentoGateway;
import com.filipecode.icompras.pedidos.application.port.out.PedidoPagoPublisher;
import com.filipecode.icompras.pedidos.application.port.out.PedidoRepository;
import com.filipecode.icompras.pedidos.application.port.out.ProdutosGateway;
import com.filipecode.icompras.pedidos.domain.DadosPagamento;
import com.filipecode.icompras.pedidos.domain.ItemPedido;
import com.filipecode.icompras.pedidos.domain.Pedido;
import com.filipecode.icompras.pedidos.domain.PedidoNaoEncontradoException;
import com.filipecode.icompras.pedidos.domain.StatusPedido;
import com.filipecode.icompras.pedidos.domain.TipoPagamento;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class PedidoService implements PedidoUseCase {

    private final PedidoRepository pedidoRepository;
    private final PedidoValidator pedidoValidator;
    private final PagamentoGateway pagamentoGateway;
    private final ClientesGateway clientesGateway;
    private final ProdutosGateway produtosGateway;
    private final PedidoPagoPublisher pedidoPagoPublisher;

    @Override
    @Transactional
    public Pedido criarPedido(Pedido pedido) {
        pedidoValidator.validar(pedido);
        pedidoRepository.salvar(pedido);
        pedido.registrarChavePagamento(pagamentoGateway.solicitarPagamento(pedido));
        pedidoRepository.salvar(pedido);

        return pedido;
    }

    // Sem @Transactional: o evento é publicado antes de o novo status ser gravado.
    @Override
    public void atualizarStatusPagamento(Long codigoPedido, String chavePagamento, boolean sucesso, String observacoes) {
        Optional<Pedido> pedidoEncontrado = pedidoRepository.buscarPorCodigoEChavePagamento(codigoPedido, chavePagamento);

        if (pedidoEncontrado.isEmpty()) {
            var mensagem = String.format("Pedido não encontrado para o código %d e chave de pagamento %s",
                    codigoPedido, chavePagamento);

            log.info(mensagem);
            return;
        }

        Pedido pedido = pedidoEncontrado.get();

        if (sucesso) {
            prepararPublicarPedidoPago(pedido);
        } else {
            pedido.recusarPagamento(observacoes);
        }

        pedidoRepository.salvar(pedido);
    }

    private void prepararPublicarPedidoPago(Pedido pedido) {
        pedido.confirmarPagamento();
        carregarDadosCliente(pedido);
        carregarItensPedido(pedido);

        pedidoPagoPublisher.publicar(pedido);
    }

    @Override
    @Transactional
    public void adicionarNovoPagamento(Long codigoPedido, String dadosCartao, TipoPagamento tipoPagamento) {
        var pedidoEncontrado = pedidoRepository.buscarPorCodigo(codigoPedido);

        if (pedidoEncontrado.isEmpty()) {
            log.info("Pedido não encontrado para o código {}", codigoPedido);

            throw new PedidoNaoEncontradoException(codigoPedido);
        }

        var pedido = pedidoEncontrado.get();
        pedido.solicitarNovoPagamento(new DadosPagamento(dadosCartao, tipoPagamento));
        pedido.registrarChavePagamento(pagamentoGateway.solicitarPagamento(pedido));

        pedidoRepository.salvar(pedido);
    }

    @Override
    @Transactional
    public void atualizarStatus(Long codigoPedido, StatusPedido status, String urlNotaFiscal, String codigoRastreio) {
        pedidoRepository.buscarPorCodigo(codigoPedido).ifPresent(pedido -> {
            pedido.atualizarStatus(status, urlNotaFiscal, codigoRastreio);
            pedidoRepository.salvar(pedido);
        });
    }

    @Override
    public Optional<Pedido> carregarDadosCompletosPedido(Long codigoPedido) {
        Optional<Pedido> pedido = pedidoRepository.buscarPorCodigo(codigoPedido);
        pedido.ifPresent(this::carregarDadosCliente);
        pedido.ifPresent(this::carregarItensPedido);

        return pedido;
    }

    private void carregarDadosCliente(Pedido pedido) {
        pedido.identificarCliente(clientesGateway.obterDados(pedido.getCodigoCliente()));
    }

    private void carregarItensPedido(Pedido pedido) {
        List<ItemPedido> itensPedido = pedidoRepository.buscarItens(pedido.getCodigo());
        pedido.carregarItens(itensPedido);
        pedido.getItens().forEach(this::carregarDadosProduto);
    }

    private void carregarDadosProduto(ItemPedido itemPedido) {
        var produto = produtosGateway.obterDados(itemPedido.getCodigoProduto());
        itemPedido.identificarProduto(produto.nome());
    }
}
