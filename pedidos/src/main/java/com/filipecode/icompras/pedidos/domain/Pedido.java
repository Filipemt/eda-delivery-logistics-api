package com.filipecode.icompras.pedidos.domain;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Getter
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class Pedido {

    private Long codigo;
    private final Long codigoCliente;
    private final LocalDateTime dataPedido;
    private final BigDecimal total;
    private String chavePagamento;
    private String observacoes;
    private StatusPedido status;
    private String codigoRastreio;
    private String urlNotaFiscal;
    private List<ItemPedido> itens;
    private DadosCliente dadosCliente;
    private DadosPagamento dadosPagamento;

    public static Pedido criar(Long codigoCliente, List<ItemPedido> itens, DadosPagamento dadosPagamento,
                               LocalDateTime dataPedido) {
        var total = itens.stream()
                .map(ItemPedido::getTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .abs();

        return new Pedido(null, codigoCliente, dataPedido, total, null, null, StatusPedido.REALIZADO,
                null, null, itens, null, dadosPagamento);
    }

    /** Recria um pedido já gravado, sem validar. Os itens são carregados à parte. */
    public static Pedido reconstituir(Long codigo, Long codigoCliente, LocalDateTime dataPedido, BigDecimal total,
                                      String chavePagamento, String observacoes, StatusPedido status,
                                      String codigoRastreio, String urlNotaFiscal) {
        return new Pedido(codigo, codigoCliente, dataPedido, total, chavePagamento, observacoes, status,
                codigoRastreio, urlNotaFiscal, null, null, null);
    }

    public void definirCodigo(Long codigo) {
        this.codigo = codigo;
    }

    public void registrarChavePagamento(String chavePagamento) {
        this.chavePagamento = chavePagamento;
    }

    public void confirmarPagamento() {
        this.status = StatusPedido.PAGO;
    }

    public void recusarPagamento(String observacoes) {
        this.status = StatusPedido.ERRO_PAGAMENTO;
        this.observacoes = observacoes;
    }

    public void solicitarNovoPagamento(DadosPagamento dadosPagamento) {
        this.dadosPagamento = dadosPagamento;
        this.status = StatusPedido.REALIZADO;
        this.observacoes = "Novo pagamento realizado, aguardando processamento!";
    }

    public void atualizarStatus(StatusPedido status, String urlNotaFiscal, String codigoRastreio) {
        this.status = status;

        if (urlNotaFiscal != null) {
            this.urlNotaFiscal = urlNotaFiscal;
        }
        if (codigoRastreio != null) {
            this.codigoRastreio = codigoRastreio;
        }
    }

    public void identificarCliente(DadosCliente dadosCliente) {
        this.dadosCliente = dadosCliente;
    }

    public void carregarItens(List<ItemPedido> itens) {
        this.itens = itens;
    }
}
