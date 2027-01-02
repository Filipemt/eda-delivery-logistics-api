package com.filipecode.icompras.pedidos.application;

import com.filipecode.icompras.pedidos.application.port.out.ClienteNaoEncontradoException;
import com.filipecode.icompras.pedidos.application.port.out.ClientesGateway;
import com.filipecode.icompras.pedidos.application.port.out.ProdutoNaoEncontradoException;
import com.filipecode.icompras.pedidos.application.port.out.ProdutosGateway;
import com.filipecode.icompras.pedidos.domain.ItemPedido;
import com.filipecode.icompras.pedidos.domain.Pedido;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class PedidoValidator {

    private final ClientesGateway clientesGateway;
    private final ProdutosGateway produtosGateway;

    public void validar(Pedido pedido) {
        Long codigoCliente = pedido.getCodigoCliente();
        validarCliente(codigoCliente);

        pedido.getItens().forEach(this::validarItem);
    }

    private void validarCliente(Long codigoCliente) {
        try{
            var cliente = clientesGateway.obterDados(codigoCliente);
            log.info("Cliente de código {} obtido com sucesso: {}", cliente.codigo(), cliente.nome());
        }
        catch (ClienteNaoEncontradoException e) {
            log.error("Cliente de código {} não encontrado", codigoCliente);

            throw new ValidationException("codigoCliente", e.getMessage());
        }
    }

    private void validarItem(ItemPedido item) {
        try{
            var produto = produtosGateway.obterDados(item.getCodigoProduto());
            log.info("Produto obtido de código: {} obtido com sucesso {}", produto.codigo(), produto.nome());
        }
        catch (ProdutoNaoEncontradoException e) {
            log.error("Produto de código {} não encontrado", item.getCodigoProduto());

            var mensagemError = "Produto de código " + item.getCodigoProduto() + " não encontrado";
            throw new ValidationException("codigoProduto", mensagemError);
        }
    }

}
