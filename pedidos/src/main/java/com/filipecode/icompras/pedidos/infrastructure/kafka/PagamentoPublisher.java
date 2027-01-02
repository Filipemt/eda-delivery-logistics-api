package com.filipecode.icompras.pedidos.infrastructure.kafka;

import com.filipecode.icompras.pedidos.application.port.out.PedidoPagoPublisher;
import com.filipecode.icompras.pedidos.domain.Pedido;
import com.filipecode.icompras.pedidos.infrastructure.representation.DetalhePedidoMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

@Component
@RequiredArgsConstructor
@Slf4j
public class PagamentoPublisher implements PedidoPagoPublisher {

    private final DetalhePedidoMapper detalhePedidoMapper;
    private final JsonMapper jsonMapper;
    private final KafkaTemplate<String, String> kafkaTemplate;

    @Value("${icompras.config.kafka.topics.pedidos-pagos}")
    private String topicPagamento;

    @Override
    public void publicar(Pedido pedido) {
        log.info("Publicando pedido pago {}", pedido.getCodigo());

        try {
            var representation = detalhePedidoMapper.map(pedido);
            var json = jsonMapper.writeValueAsString(representation);

            kafkaTemplate.send(topicPagamento, "dados", json);
        }
        catch (JacksonException e) {
            log.error("Erro ao converter pedido para JSON", e);

        } catch (RuntimeException e) {
            log.error("Erro técnico ao publicar no tópico de pedidos", e);
        }
    }
}
