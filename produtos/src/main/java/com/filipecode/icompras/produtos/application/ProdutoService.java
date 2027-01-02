package com.filipecode.icompras.produtos.application;

import com.filipecode.icompras.produtos.application.port.in.ProdutoUseCase;
import com.filipecode.icompras.produtos.application.port.out.ProdutoRepository;
import com.filipecode.icompras.produtos.domain.Produto;
import com.filipecode.icompras.produtos.domain.ProdutoNaoEncontradoException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
@RequiredArgsConstructor
public class ProdutoService implements ProdutoUseCase {

    private final ProdutoRepository produtoRepository;

    @Override
    @Transactional
    public Produto salvar(String nome, BigDecimal valorUnitario) {
        return produtoRepository.salvar(new Produto(nome, valorUnitario));
    }

    @Override
    public Produto obterPorCodigo(Long codigo) {
        return buscarProduto(codigo);
    }

    @Override
    public Page<Produto> listar(String nome, Pageable pageable) {
        return produtoRepository.listarAtivos(nome, pageable);
    }

    @Override
    @Transactional
    public Produto atualizar(Long codigo, String nome, BigDecimal valorUnitario) {
        Produto produto = buscarProduto(codigo);
        produto.atualizarDados(nome, valorUnitario);

        return produtoRepository.salvar(produto);
    }

    @Override
    @Transactional
    public Produto atualizarParcial(Long codigo, String nome, BigDecimal valorUnitario) {
        Produto produto = buscarProduto(codigo);
        produto.atualizarDadosParciais(nome, valorUnitario);

        return produtoRepository.salvar(produto);
    }

    @Override
    @Transactional
    public void deletar(Long codigo) {
        Produto produto = buscarProduto(codigo);
        produto.desativar();
        produtoRepository.salvar(produto);
    }

    private Produto buscarProduto(Long codigo) {
        return produtoRepository.buscarAtivoPorCodigo(codigo)
                .orElseThrow(() -> new ProdutoNaoEncontradoException(codigo));
    }
}
