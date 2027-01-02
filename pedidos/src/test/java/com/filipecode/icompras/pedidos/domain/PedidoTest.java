package com.filipecode.icompras.pedidos.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullSource;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PedidoTest {

    private static final LocalDateTime AGORA = LocalDateTime.of(2027, 1, 1, 10, 30);

    @Test
    void pedidoNovoNasceRealizadoSemCodigoESemChave() {
        DadosPagamento dados = new DadosPagamento("4111", TipoPagamento.CREDIT);
        ItemPedido item = item(1, "10.00");

        Pedido pedido = Pedido.criar(5L, List.of(item), dados, AGORA);

        assertThat(pedido.getStatus()).isEqualTo(StatusPedido.REALIZADO);
        assertThat(pedido.getCodigoCliente()).isEqualTo(5L);
        assertThat(pedido.getDataPedido()).isEqualTo(AGORA);
        assertThat(pedido.getDadosPagamento()).isEqualTo(dados);
        assertThat(pedido.getItens()).containsExactly(item);
        assertThat(pedido.getCodigo()).isNull();
        assertThat(pedido.getChavePagamento()).isNull();
    }

    @Test
    void totalEASomaDosItensComOPrecoInformado() {
        Pedido pedido = novoPedido(item(2, "10.00"), item(1, "5.50"));

        assertThat(pedido.getTotal()).isEqualTo(new BigDecimal("25.50"));
    }

    @Test
    void totalNegativoViraPositivo() {
        assertThat(novoPedido(item(2, "-10.00")).getTotal()).isEqualTo(new BigDecimal("20.00"));
    }

    @Test
    void absolutoEAplicadoSobreASomaENaoSobreCadaItem() {
        assertThat(novoPedido(item(1, "10.00"), item(1, "-30.00")).getTotal())
                .isEqualTo(new BigDecimal("20.00"));
    }

    @Test
    void totalNaoEArredondado() {
        assertThat(novoPedido(item(3, "10.005")).getTotal()).isEqualTo(new BigDecimal("30.015"));
    }

    @Test
    void aceitaPedidoSemItensEQuantidadeZero() {
        assertThat(novoPedido().getTotal()).isEqualTo(BigDecimal.ZERO);
        assertThat(novoPedido(item(0, "10.00")).getTotal()).isEqualTo(new BigDecimal("0.00"));
    }

    @Test
    void naoCriaPedidoSemListaDeItensOuComItemNulo() {
        assertThatThrownBy(() -> Pedido.criar(1L, null, null, AGORA)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> Pedido.criar(1L, Arrays.asList((ItemPedido) null), null, AGORA))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void registraOCodigoEAChaveDePagamento() {
        Pedido pedido = novoPedido();

        pedido.definirCodigo(9L);
        pedido.registrarChavePagamento("chave");

        assertThat(pedido.getCodigo()).isEqualTo(9L);
        assertThat(pedido.getChavePagamento()).isEqualTo("chave");
    }

    @ParameterizedTest
    @EnumSource(StatusPedido.class)
    @NullSource
    void pagamentoAprovadoMarcaPagoEmQualquerEstadoSemLimparObservacoes(StatusPedido origem) {
        Pedido pedido = gravado(origem, "recusa anterior");

        pedido.confirmarPagamento();

        assertThat(pedido.getStatus()).isEqualTo(StatusPedido.PAGO);
        assertThat(pedido.getObservacoes()).isEqualTo("recusa anterior");
        assertThat(pedido.getUrlNotaFiscal()).isEqualTo("url");
        assertThat(pedido.getCodigoRastreio()).isEqualTo("BR1");
    }

    @ParameterizedTest
    @EnumSource(StatusPedido.class)
    void pagamentoRecusadoRegistraOMotivoEmQualquerEstado(StatusPedido origem) {
        Pedido pedido = gravado(origem, "anterior");

        pedido.recusarPagamento("sem saldo");

        assertThat(pedido.getStatus()).isEqualTo(StatusPedido.ERRO_PAGAMENTO);
        assertThat(pedido.getObservacoes()).isEqualTo("sem saldo");
    }

    @Test
    void recusaSemMotivoApagaAsObservacoes() {
        Pedido pedido = gravado(StatusPedido.REALIZADO, "anterior");

        pedido.recusarPagamento(null);

        assertThat(pedido.getObservacoes()).isNull();
    }

    @ParameterizedTest
    @EnumSource(StatusPedido.class)
    void novoPagamentoReabreOPedidoEmQualquerEstadoMantendoNotaERastreio(StatusPedido origem) {
        Pedido pedido = gravado(origem, "anterior");
        DadosPagamento dados = new DadosPagamento(null, null);

        pedido.solicitarNovoPagamento(dados);

        assertThat(pedido.getStatus()).isEqualTo(StatusPedido.REALIZADO);
        assertThat(pedido.getObservacoes()).isEqualTo("Novo pagamento realizado, aguardando processamento!");
        assertThat(pedido.getDadosPagamento()).isEqualTo(dados);
        assertThat(pedido.getUrlNotaFiscal()).isEqualTo("url");
        assertThat(pedido.getCodigoRastreio()).isEqualTo("BR1");
    }

    @ParameterizedTest
    @EnumSource(StatusPedido.class)
    @NullSource
    void statusRecebidoEAplicadoSemConferirOEstadoAtual(StatusPedido novo) {
        Pedido pedido = gravado(StatusPedido.ENVIADO, null);

        pedido.atualizarStatus(novo, null, null);

        assertThat(pedido.getStatus()).isEqualTo(novo);
        assertThat(pedido.getUrlNotaFiscal()).isEqualTo("url");
        assertThat(pedido.getCodigoRastreio()).isEqualTo("BR1");
    }

    @Test
    void atualizacaoDeStatusSubstituiNotaERastreioInformados() {
        Pedido pedido = gravado(StatusPedido.PAGO, null);

        pedido.atualizarStatus(StatusPedido.FATURADO, "nova-url", "BR2");

        assertThat(pedido.getUrlNotaFiscal()).isEqualTo("nova-url");
        assertThat(pedido.getCodigoRastreio()).isEqualTo("BR2");
    }

    @Test
    void recebeOsDadosDoClienteEOsItensCarregados() {
        Pedido pedido = gravado(StatusPedido.PAGO, null);
        DadosCliente cliente = new DadosCliente(1L, "João", null, null, null, null, null, null);
        List<ItemPedido> itens = new ArrayList<>(List.of(item(1, "1.00")));

        pedido.identificarCliente(cliente);
        pedido.carregarItens(itens);

        assertThat(pedido.getDadosCliente()).isEqualTo(cliente);
        assertThat(pedido.getItens()).isEqualTo(itens);
    }

    private static ItemPedido item(int quantidade, String valorUnitario) {
        return new ItemPedido(1L, quantidade, new BigDecimal(valorUnitario));
    }

    private static Pedido novoPedido(ItemPedido... itens) {
        return Pedido.criar(1L, List.of(itens), null, AGORA);
    }

    private static Pedido gravado(StatusPedido status, String observacoes) {
        return Pedido.reconstituir(1L, 1L, AGORA, new BigDecimal("10.00"), "chave", observacoes, status, "BR1", "url");
    }
}
