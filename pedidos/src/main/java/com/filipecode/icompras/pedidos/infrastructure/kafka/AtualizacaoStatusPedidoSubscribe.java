package com.filipecode.icompras.pedidos.infrastructure.kafka;

import com.filipecode.icompras.pedidos.application.port.in.PedidoUseCase;
import com.filipecode.icompras.pedidos.infrastructure.kafka.dto.AtualizacaoStatusPedidoDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Slf4j
@Component
@RequiredArgsConstructor
public class AtualizacaoStatusPedidoSubscribe {

    private final PedidoUseCase pedidoUseCase;
    private final JsonMapper jsonMapper;

    @KafkaListener(groupId = "${spring.kafka.consumer.group-id}", topics = {
            "${icompras.config.kafka.topics.pedidos-faturados}",
            "${icompras.config.kafka.topics.pedidos-enviados}"
    })
    private void receberAtualizacao(String json) {
        log.info("Recebendo atualização de status do pedido: {}", json);

        try {
            var atualizacaoStatus = jsonMapper.readValue(json, AtualizacaoStatusPedidoDTO.class);
            pedidoUseCase.atualizarStatus(
                    atualizacaoStatus.codigo(),
                    atualizacaoStatus.statusPedido(),
                    atualizacaoStatus.urlNotaFiscal(),
                    atualizacaoStatus.codigoRastreio()
            );

            log.info("Status do pedido atualizado com sucesso: {}", json);
        } catch (Exception e) {
            log.error("Erro ao processar atualização de status do pedido: {}", json, e.getMessage());
        }


    }
}
