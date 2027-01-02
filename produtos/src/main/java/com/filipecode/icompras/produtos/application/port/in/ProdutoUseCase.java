package com.filipecode.icompras.produtos.application.port.in;

import com.filipecode.icompras.produtos.domain.Produto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;

public interface ProdutoUseCase {

    Produto salvar(String nome, BigDecimal valorUnitario);

    Produto obterPorCodigo(Long codigo);

    Page<Produto> listar(String nome, Pageable pageable);

    Produto atualizar(Long codigo, String nome, BigDecimal valorUnitario);

    Produto atualizarParcial(Long codigo, String nome, BigDecimal valorUnitario);

    void deletar(Long codigo);
}
