package com.filipecode.icompras.logistica.infrastructure.messaging;

import tools.jackson.databind.json.JsonMapper;
import com.filipecode.icompras.logistica.application.port.out.EnvioPedidoPublisher;
import com.filipecode.icompras.logistica.domain.EnvioPedido;
import com.filipecode.icompras.logistica.infrastructure.messaging.dto.AtualizacaoEnvioPedido;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class EnvioPedidoKafkaPublisher implements EnvioPedidoPublisher {

    private final JsonMapper jsonMapper;
    private final KafkaTemplate<String, String> kafkaTemplate;

    @Value("${icompras.config.kafka.topics.pedidos-enviados}")
    private String topico;

    @Override
    public void publicar(EnvioPedido envioPedido) {
        var atualizacaoEnvioPedido = new AtualizacaoEnvioPedido(
                envioPedido.codigoPedido(), envioPedido.statusPedido(), envioPedido.codigoRastreio());

        log.info("Publicando pedido enviado: {}", atualizacaoEnvioPedido);

        try {
            var json = jsonMapper.writeValueAsString(atualizacaoEnvioPedido);
            kafkaTemplate.send(topico, "Dados pedido enviado", json);
            log.info("Pedido publicado com sucesso: {}, codigo de rastreio: {}", json, atualizacaoEnvioPedido.codigoRastreio());
        } catch (Exception e) {
            log.info("Erro ao publicar envio do pedido", e);
        }
    }
}
