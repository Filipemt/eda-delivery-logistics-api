package com.filipecode.icompras.faturamento.domain;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class PedidoTest {

    private static Pedido pedidoComCodigo(Long codigo) {
        return new Pedido(codigo, null, null, null, List.of());
    }

    @Test
    void nomeDoArquivoDaNotaUsaOCodigoDoPedido() {
        assertThat(pedidoComCodigo(102L).nomeArquivoNotaFiscal())
                .isEqualTo("notafiscal_pedido_102.pdf");
    }

    @Test
    void nomeDoArquivoDeUmPedidoSemCodigoUsaNull() {
        assertThat(pedidoComCodigo(null).nomeArquivoNotaFiscal())
                .isEqualTo("notafiscal_pedido_null.pdf");
    }

    @Test
    void pedidoMantemOTotalRecebidoSemSomarOsItens() {
        var item = new ItemPedido(10L, "Caneta", 3, new BigDecimal("5.50"), new BigDecimal("16.50"));
        var pedido = new Pedido(102L, null, "2027-01-01", new BigDecimal("35.50"), List.of(item));

        assertThat(pedido.total()).isEqualByComparingTo("35.50");
    }
}
