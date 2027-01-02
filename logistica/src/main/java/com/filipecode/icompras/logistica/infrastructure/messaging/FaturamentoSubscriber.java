package com.filipecode.icompras.logistica.infrastructure.messaging;

import tools.jackson.databind.json.JsonMapper;
import com.filipecode.icompras.logistica.application.port.in.EnvioPedidoUseCase;
import com.filipecode.icompras.logistica.infrastructure.messaging.dto.AtualizacaoFaturamentoDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@Slf4j
@RequiredArgsConstructor
public class FaturamentoSubscriber {

    private final JsonMapper jsonMapper;
    private final EnvioPedidoUseCase envioPedidoUseCase;

    @KafkaListener(
            groupId = "${spring.kafka.consumer.group-id}",
            topics = "${icompras.config.kafka.topics.pedidos-faturados}")
    public void listen(String json) {

        log.info("Recebendo pedido para envio: {}", json);

        try {
            var representation = jsonMapper.readValue(json, AtualizacaoFaturamentoDTO.class);
            envioPedidoUseCase.enviar(representation.codigo());

            log.info("Pedido de código {} processado com sucesso: {}", representation.codigo(), json);
        } catch (Exception e) {
            log.error("Erro ao preparar pedido para envio", e);
        }
    }
}
