package com.filipecode.icompras.faturamento.infrastructure.kafka;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.filipecode.icompras.faturamento.application.port.in.FaturamentoUseCase;
import com.filipecode.icompras.faturamento.domain.Pedido;
import com.filipecode.icompras.faturamento.infrastructure.kafka.dto.DetalhePedidoDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@Slf4j
@RequiredArgsConstructor
public class PedidoPagoSubscribe {

    private final ObjectMapper objectMapper;
    private final FaturamentoUseCase faturamentoUseCase;
    private final PedidoKafkaMapper pedidoMapper;

    @KafkaListener(groupId = "i-compras-faturamento",
            topics = "${icompras.config.kafka.topics.pedidos-pagos}")
    public void listen(String json) {

        try {
            log.info("Recebendo pedido para faturamento: {}", json);
            var representation = objectMapper.readValue(json, DetalhePedidoDTO.class);
            Pedido pedido = pedidoMapper.map(representation);

            faturamentoUseCase.faturar(pedido);

        } catch (Exception e) {
            log.error("Erro na consumação do tópico de pedidos pagos", e.getMessage());
        }
    }
}
