package com.filipecode.icompras.logistica.domain;

import java.util.random.RandomGenerator;

public record EnvioPedido(Long codigoPedido, StatusPedido statusPedido, String codigoRastreio) {

    // O código do pedido não é validado: uma mensagem sem ele continua gerando o envio
    public static EnvioPedido enviar(Long codigoPedido, RandomGenerator random) {
        return new EnvioPedido(codigoPedido, StatusPedido.ENVIADO, gerarCodigoRastreio(random));
    }

    private static String gerarCodigoRastreio(RandomGenerator random) {
        char letra1 = (char) ('A' + random.nextInt(26));
        char letra2 = (char) ('A' + random.nextInt(26));

        int numeros = 100000000 + random.nextInt(900000000);

        return "BR" + letra1 + letra2 + numeros;
    }
}
