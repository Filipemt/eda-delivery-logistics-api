package com.filipecode.icompras.pedidos.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ItemPedidoTest {

    @ParameterizedTest
    @CsvSource({
            "2, 10.00, 20.00",
            "0, 10.00, 0.00",
            "-2, 10.00, -20.00",
            "2, -10.00, -20.00",
            "3, 10.005, 30.015"
    })
    void totalDoItemMantemSinalEEscala(int quantidade, BigDecimal valorUnitario, BigDecimal esperado) {
        assertThat(new ItemPedido(1L, quantidade, valorUnitario).getTotal()).isEqualTo(esperado);
    }

    @Test
    void itemSemQuantidadeOuSemValorNaoTemTotal() {
        assertThatThrownBy(() -> new ItemPedido(1L, null, BigDecimal.ONE).getTotal())
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new ItemPedido(1L, 1, null).getTotal())
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void nomeDoProdutoEPreenchidoDepois() {
        ItemPedido item = ItemPedido.reconstituir(7L, 1L, 1, BigDecimal.ONE);

        item.identificarProduto("Fone");

        assertThat(item.getCodigo()).isEqualTo(7L);
        assertThat(item.getNome()).isEqualTo("Fone");
    }
}
