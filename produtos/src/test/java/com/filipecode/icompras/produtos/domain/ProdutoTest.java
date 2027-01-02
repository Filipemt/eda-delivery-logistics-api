package com.filipecode.icompras.produtos.domain;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class ProdutoTest {

    @Test
    void produtoNovoNasceAtivoESemCodigo() {
        Produto produto = new Produto("Fone Bluetooth", new BigDecimal("249.90"));

        assertThat(produto.getCodigo()).isNull();
        assertThat(produto.getNome()).isEqualTo("Fone Bluetooth");
        assertThat(produto.getValorUnitario()).isEqualTo(new BigDecimal("249.90"));
        assertThat(produto.isAtivo()).isTrue();
    }

    @Test
    void criacaoNaoArredondaOValor() {
        Produto produto = new Produto("Fone", new BigDecimal("0.001"));

        assertThat(produto.getValorUnitario()).isEqualTo(new BigDecimal("0.001"));
    }

    @Test
    void reconstituirAceitaDadosGravadosForaDasRegras() {
        Produto produto = Produto.reconstituir(1L, "  ", new BigDecimal("0.00"), false);

        assertThat(produto.getCodigo()).isEqualTo(1L);
        assertThat(produto.getNome()).isEqualTo("  ");
        assertThat(produto.getValorUnitario()).isEqualTo(new BigDecimal("0.00"));
        assertThat(produto.isAtivo()).isFalse();
    }

    @Test
    void atualizacaoTotalSubstituiNomeEValor() {
        Produto produto = produtoGravado();

        produto.atualizarDados("Fone Pro", new BigDecimal("10.999"));

        assertThat(produto.getCodigo()).isEqualTo(1L);
        assertThat(produto.getNome()).isEqualTo("Fone Pro");
        assertThat(produto.getValorUnitario()).isEqualTo(new BigDecimal("10.999"));
    }

    @Test
    void atualizacaoParcialPreservaNomeNaoInformado() {
        Produto produto = produtoGravado();

        produto.atualizarDadosParciais(null, new BigDecimal("199.90"));

        assertThat(produto.getNome()).isEqualTo("Fone Bluetooth");
        assertThat(produto.getValorUnitario()).isEqualTo(new BigDecimal("199.90"));
    }

    @Test
    void atualizacaoParcialPreservaValorNaoInformado() {
        Produto produto = produtoGravado();

        produto.atualizarDadosParciais("Fone Pro", null);

        assertThat(produto.getNome()).isEqualTo("Fone Pro");
        assertThat(produto.getValorUnitario()).isEqualTo(new BigDecimal("249.90"));
    }

    @Test
    void atualizacaoParcialAceitaNomeEmBranco() {
        Produto produto = produtoGravado();

        produto.atualizarDadosParciais("   ", null);

        assertThat(produto.getNome()).isEqualTo("   ");
    }

    @Test
    void atualizacaoParcialVaziaNaoAlteraProdutoComDadosForaDasRegras() {
        Produto produto = Produto.reconstituir(1L, "", new BigDecimal("0.00"), true);

        produto.atualizarDadosParciais(null, null);

        assertThat(produto.getNome()).isEmpty();
        assertThat(produto.getValorUnitario()).isEqualTo(new BigDecimal("0.00"));
    }

    @Test
    void desativarTornaOProdutoInativo() {
        Produto produto = produtoGravado();

        produto.desativar();

        assertThat(produto.isAtivo()).isFalse();
    }

    private static Produto produtoGravado() {
        return Produto.reconstituir(1L, "Fone Bluetooth", new BigDecimal("249.90"), true);
    }
}
