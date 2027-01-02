package com.filipecode.icompras.logistica.application;

import com.filipecode.icompras.logistica.application.port.in.EnvioPedidoUseCase;
import com.filipecode.icompras.logistica.application.port.out.EnvioPedidoPublisher;
import com.filipecode.icompras.logistica.domain.EnvioPedido;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Random;

@Service
@RequiredArgsConstructor
public class EnvioPedidoService implements EnvioPedidoUseCase {

    private final EnvioPedidoPublisher envioPedidoPublisher;

    @Override
    public void enviar(Long codigoPedido) {
        envioPedidoPublisher.publicar(EnvioPedido.enviar(codigoPedido, new Random()));
    }
}
