package com.filipecode.icompras.produtos.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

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

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "   ", "\t\n", "\u2003"})
    void criacaoEAtualizacaoTotalExigemNome(String nome) {
        recusaNaCriacaoENaAtualizacaoTotal(nome, BigDecimal.TEN, "Nome é obrigatório");
    }

    @Test
    void nomeAceitaExatamente100Caracteres() {
        String nome = "a".repeat(100);
        Produto produto = produtoGravado();

        assertThat(new Produto(nome, BigDecimal.TEN).getNome()).isEqualTo(nome);
        produto.atualizarDados(nome, BigDecimal.TEN);
        assertThat(produto.getNome()).isEqualTo(nome);
        produto.atualizarDadosParciais(nome, null);
        assertThat(produto.getNome()).isEqualTo(nome);
    }

    @Test
    void criacaoEAtualizacaoTotalRecusamNomeCom101Caracteres() {
        recusaNaCriacaoENaAtualizacaoTotal("a".repeat(101), BigDecimal.TEN, "Nome deve ter no máximo 100 caracteres");
    }

    @Test
    void criacaoEAtualizacaoTotalExigemValor() {
        recusaNaCriacaoENaAtualizacaoTotal("Fone", null, "Valor unitário é obrigatório");
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "0.00", "-0.001", "-10"})
    void criacaoEAtualizacaoTotalExigemValorMaiorQueZero(String valor) {
        recusaNaCriacaoENaAtualizacaoTotal("Fone", new BigDecimal(valor), "Valor unitário deve ser maior que zero");
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-10"})
    void atualizacaoParcialRecusaValorNaoPositivoSemAlterarNada(String valor) {
        Produto produto = produtoGravado();

        assertThatThrownBy(() -> produto.atualizarDadosParciais("Fone Pro", new BigDecimal(valor)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Valor unitário deve ser maior que zero");
        assertInalterado(produto);
    }

    @Test
    void atualizacaoParcialRecusaNomeCom101CaracteresSemAlterarNada() {
        Produto produto = produtoGravado();

        assertThatThrownBy(() -> produto.atualizarDadosParciais("a".repeat(101), BigDecimal.TEN))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Nome deve ter no máximo 100 caracteres");
        assertInalterado(produto);
    }

    private static void recusaNaCriacaoENaAtualizacaoTotal(String nome, BigDecimal valor, String mensagem) {
        assertThatThrownBy(() -> new Produto(nome, valor))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(mensagem);

        Produto produto = produtoGravado();
        assertThatThrownBy(() -> produto.atualizarDados(nome, valor))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(mensagem);
        assertInalterado(produto);
    }

    private static void assertInalterado(Produto produto) {
        assertThat(produto.getNome()).isEqualTo("Fone Bluetooth");
        assertThat(produto.getValorUnitario()).isEqualTo(new BigDecimal("249.90"));
    }

    private static Produto produtoGravado() {
        return Produto.reconstituir(1L, "Fone Bluetooth", new BigDecimal("249.90"), true);
    }
}
