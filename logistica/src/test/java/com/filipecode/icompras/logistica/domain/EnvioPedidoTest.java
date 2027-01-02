package com.filipecode.icompras.logistica.domain;

import org.junit.jupiter.api.Test;

import java.util.Random;
import java.util.random.RandomGenerator;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

class EnvioPedidoTest {

    @Test
    void envioMantemOCodigoDoPedidoEMarcaComoEnviado() {
        EnvioPedido envio = EnvioPedido.enviar(101L, new Random(1));

        assertThat(envio.codigoPedido()).isEqualTo(101L);
        assertThat(envio.statusPedido()).isEqualTo(StatusPedido.ENVIADO);
    }

    @Test
    void envioAceitaPedidoSemCodigo() {
        EnvioPedido envio = EnvioPedido.enviar(null, new Random(1));

        assertThat(envio.codigoPedido()).isNull();
        assertThat(envio.statusPedido()).isEqualTo(StatusPedido.ENVIADO);
        assertThat(envio.codigoRastreio()).isNotBlank();
    }

    @Test
    void codigoDeRastreioTemBrDuasLetrasENoveDigitos() {
        Random random = new Random(42);

        assertThat(IntStream.range(0, 1_000))
                .allSatisfy(i -> assertThat(EnvioPedido.enviar(1L, random).codigoRastreio())
                        .matches("BR[A-Z]{2}[1-9][0-9]{8}"));
    }

    @Test
    void codigoDeRastreioComecaEmAaE100000000() {
        EnvioPedido envio = EnvioPedido.enviar(1L, sorteandoSempre(limite -> 0));

        assertThat(envio.codigoRastreio()).isEqualTo("BRAA100000000");
    }

    @Test
    void codigoDeRastreioTerminaEmZzE999999999() {
        EnvioPedido envio = EnvioPedido.enviar(1L, sorteandoSempre(limite -> limite - 1));

        assertThat(envio.codigoRastreio()).isEqualTo("BRZZ999999999");
    }

    private static RandomGenerator sorteandoSempre(java.util.function.IntUnaryOperator sorteio) {
        return new RandomGenerator() {
            @Override
            public int nextInt(int limite) {
                return sorteio.applyAsInt(limite);
            }

            @Override
            public long nextLong() {
                throw new UnsupportedOperationException();
            }
        };
    }
}
