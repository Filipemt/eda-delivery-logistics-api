package com.filipecode.icompras.pedidos.infrastructure.feign;

import com.filipecode.icompras.pedidos.infrastructure.feign.dto.ProdutoDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "produtos", url = "${icompras.pedidos.clients.produtos.url}")
public interface ProdutosClient {

    @GetMapping("{codigo}")
    ResponseEntity<ProdutoDTO> obterDados(@PathVariable("codigo") Long codigo);
}
