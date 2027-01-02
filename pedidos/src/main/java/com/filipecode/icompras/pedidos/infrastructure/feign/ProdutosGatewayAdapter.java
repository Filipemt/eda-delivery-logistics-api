package com.filipecode.icompras.pedidos.infrastructure.feign;

import com.filipecode.icompras.pedidos.application.port.out.ProdutoCadastrado;
import com.filipecode.icompras.pedidos.application.port.out.ProdutoNaoEncontradoException;
import com.filipecode.icompras.pedidos.application.port.out.ProdutosGateway;
import com.filipecode.icompras.pedidos.infrastructure.feign.dto.ProdutoDTO;
import feign.FeignException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ProdutosGatewayAdapter implements ProdutosGateway {

    private final ProdutosClient produtosClient;

    @Override
    public ProdutoCadastrado obterDados(Long codigoProduto) {
        try {
            ProdutoDTO produto = produtosClient.obterDados(codigoProduto).getBody();

            return produto == null ? null : new ProdutoCadastrado(produto.codigo(), produto.nome());
        } catch (FeignException.NotFound e) {
            throw new ProdutoNaoEncontradoException(e);
        }
    }
}
