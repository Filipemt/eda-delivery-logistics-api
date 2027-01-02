package com.filipecode.icompras.produtos.application.port.out;

import com.filipecode.icompras.produtos.domain.Produto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Optional;

public interface ProdutoRepository {

    /** Devolve o produto gravado, já com o código gerado quando for novo. */
    Produto salvar(Produto produto);

    Optional<Produto> buscarAtivoPorCodigo(Long codigo);

    Page<Produto> listarAtivos(String nome, Pageable pageable);
}
