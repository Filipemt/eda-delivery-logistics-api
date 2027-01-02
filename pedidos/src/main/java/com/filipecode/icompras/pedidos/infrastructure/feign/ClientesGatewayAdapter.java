package com.filipecode.icompras.pedidos.infrastructure.feign;

import com.filipecode.icompras.pedidos.application.port.out.ClienteNaoEncontradoException;
import com.filipecode.icompras.pedidos.application.port.out.ClientesGateway;
import com.filipecode.icompras.pedidos.domain.DadosCliente;
import com.filipecode.icompras.pedidos.infrastructure.feign.dto.ClienteDTO;
import feign.FeignException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ClientesGatewayAdapter implements ClientesGateway {

    private final ClientesClient clientesClient;

    @Override
    public DadosCliente obterDados(Long codigoCliente) {
        try {
            ClienteDTO cliente = clientesClient.obterDados(codigoCliente).getBody();

            return cliente == null ? null : new DadosCliente(cliente.codigo(), cliente.nome(), cliente.cpf(),
                    cliente.logradouro(), cliente.numero(), cliente.bairro(), cliente.email(), cliente.telefone());
        } catch (FeignException.NotFound e) {
            throw new ClienteNaoEncontradoException(e);
        }
    }
}
