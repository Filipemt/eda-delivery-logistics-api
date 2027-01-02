package com.filipecode.icompras.clientes.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ClienteTest {

    private static final String CPF = "52998224725";

    @Test
    void criaClienteAtivoSemCodigoEComCpfSemMascara() {
        Cliente cliente = new Cliente("Fulano", "529.982.247-25", "Rua A", "10", "Centro", "fulano@email.com", "11999999999");

        assertThat(cliente.getCodigo()).isNull();
        assertThat(cliente.isAtivo()).isTrue();
        assertDados(cliente, "Fulano", CPF, "Rua A", "10", "Centro", "fulano@email.com", "11999999999");
    }

    @Test
    void criaClienteSomenteComNomeECpf() {
        Cliente cliente = new Cliente("Fulano", CPF, null, null, null, null, null);

        assertDados(cliente, "Fulano", CPF, null, null, null, null, null);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "   ", "\t\n"})
    void recusaNomeAusenteOuEmBrancoNaCriacaoENaAtualizacaoTotal(String nome) {
        assertThatThrownBy(() -> new Cliente(nome, CPF, null, null, null, null, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Nome é obrigatório");
        Cliente cliente = clienteGravado();
        assertThatThrownBy(() -> cliente.atualizarDados(nome, CPF, null, null, null, null, null))
                .hasMessage("Nome é obrigatório");
        assertInalterado(cliente);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "  "})
    void recusaCpfAusenteNaCriacaoENaAtualizacaoTotal(String cpf) {
        assertThatThrownBy(() -> new Cliente("Fulano", cpf, null, null, null, null, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("CPF é obrigatório");
        Cliente cliente = clienteGravado();
        assertThatThrownBy(() -> cliente.atualizarDados("Fulano", cpf, null, null, null, null, null))
                .hasMessage("CPF é obrigatório");
        assertInalterado(cliente);
    }

    @Test
    void aceitaCpfSoComHifenNaCriacaoENasAtualizacoes() {
        Cliente cliente = new Cliente("Fulano", "529982247-25", null, null, null, null, null);
        assertThat(cliente.getCpf()).isEqualTo(Cpf.of(CPF));

        cliente.atualizarDados("Fulano", "111444777-35", null, null, null, null, null);
        assertThat(cliente.getCpf()).isEqualTo(Cpf.of("11144477735"));

        cliente.atualizarDadosParciais(null, "529982247-25", null, null, null, null, null);
        assertThat(cliente.getCpf()).isEqualTo(Cpf.of(CPF));
    }

    @ParameterizedTest
    @ValueSource(strings = {"12345678900", "11111111111", "529-982.247.25"})
    void recusaCpfInvalidoNaCriacaoENasAtualizacoes(String cpf) {
        assertThatThrownBy(() -> new Cliente("Fulano", cpf, null, null, null, null, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("CPF inválido");
        Cliente cliente = clienteGravado();
        assertThatThrownBy(() -> cliente.atualizarDados("Novo", cpf, null, null, null, null, null))
                .hasMessage("CPF inválido");
        assertThatThrownBy(() -> cliente.atualizarDadosParciais("Novo", cpf, null, null, null, null, null))
                .hasMessage("CPF inválido");
        assertInalterado(cliente);
    }

    @Test
    void recusaCpfVazioNaAtualizacaoParcial() {
        Cliente cliente = clienteGravado();

        assertThatThrownBy(() -> cliente.atualizarDadosParciais(null, "", null, null, null, null, null))
                .hasMessage("CPF inválido");
        assertInalterado(cliente);
    }

    @Test
    void aceitaTextosNoTamanhoMaximo() {
        String email = "a".repeat(64) + "@" + "b".repeat(63) + "." + "c".repeat(21);
        Cliente cliente = new Cliente("n".repeat(150), CPF, "l".repeat(100), "1".repeat(10), "b".repeat(100),
                email, "9".repeat(20));

        assertThat(cliente.getNome()).hasSize(150);
        assertThat(cliente.getEmail()).hasSize(150);
    }

    @Test
    void recusaTextosAcimaDoTamanhoMaximo() {
        String email = "a".repeat(64) + "@" + "b".repeat(63) + "." + "c".repeat(22);

        assertRecusaNasTresOperacoes("n".repeat(151), null, null, null, null, null,
                "Nome deve ter no máximo 150 caracteres");
        assertRecusaNasTresOperacoes("Novo", "l".repeat(101), null, null, null, null,
                "Logradouro deve ter no máximo 100 caracteres");
        assertRecusaNasTresOperacoes("Novo", null, "1".repeat(11), null, null, null,
                "Número deve ter no máximo 10 caracteres");
        assertRecusaNasTresOperacoes("Novo", null, null, "b".repeat(101), null, null,
                "Bairro deve ter no máximo 100 caracteres");
        assertRecusaNasTresOperacoes("Novo", null, null, null, email, null,
                "E-mail deve ter no máximo 150 caracteres");
        assertRecusaNasTresOperacoes("Novo", null, null, null, null, "9".repeat(21),
                "Telefone deve ter no máximo 20 caracteres");
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "fulano@email.com", "a@localhost", "a.b+c@sub.dominio.com.br", "joão@domínio.com",
            "\"a b\"@email.com", "a@[192.168.0.1]", "a@[IPv6:::1]"})
    void aceitaOsEmailsAceitosPelaApi(String email) {
        assertThat(new Cliente("Fulano", CPF, null, null, null, email, null).getEmail()).isEqualTo(email);
    }

    @ParameterizedTest
    @ValueSource(strings = {" ", "fulano", "@email.com", "fulano@", "a b@email.com", "a..b@email.com",
            ".a@email.com", "a@email..com", "a@email.com.", "a@-email.com", "a@email .com", "a@[::1]"})
    void recusaEmailMalFormado(String email) {
        assertRecusaNasTresOperacoes("Novo", null, null, null, email, null, "E-mail inválido");
    }

    @Test
    void recusaParteLocalDoEmailComMaisDe64Caracteres() {
        assertRecusaNasTresOperacoes("Novo", null, null, null, "a".repeat(65) + "@email.com", null, "E-mail inválido");
    }

    @Test
    void atualizacaoTotalSubstituiTodosOsCamposEApagaOsOmitidos() {
        Cliente cliente = clienteGravado();

        cliente.atualizarDados("Ciclano", "111.444.777-35", null, null, null, "", null);

        assertDados(cliente, "Ciclano", "11144477735", null, null, null, "", null);
        assertThat(cliente.getCodigo()).isEqualTo(1L);
        assertThat(cliente.isAtivo()).isTrue();
    }

    @Test
    void atualizacaoParcialAlteraSomenteOsCamposInformados() {
        Cliente cliente = clienteGravado();

        cliente.atualizarDadosParciais(null, null, null, null, null, "novo@email.com", null);

        assertDados(cliente, "Fulano", CPF, "Rua A", "10", "Centro", "novo@email.com", "11999999999");
    }

    @Test
    void atualizacaoParcialAlteraTodosOsCamposInformados() {
        Cliente cliente = clienteGravado();

        cliente.atualizarDadosParciais("Ciclano", "111.444.777-35", "Rua B", "20", "Jardim", "c@email.com", "11888888888");

        assertDados(cliente, "Ciclano", "11144477735", "Rua B", "20", "Jardim", "c@email.com", "11888888888");
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   "})
    void atualizacaoParcialAceitaNomeEEmailVazios(String nome) {
        Cliente cliente = clienteGravado();

        cliente.atualizarDadosParciais(nome, null, null, null, null, "", null);

        assertThat(cliente.getNome()).isEqualTo(nome);
        assertThat(cliente.getEmail()).isEmpty();
    }

    @Test
    void reconstituiDadosGravadosSemValidar() {
        Cliente cliente = Cliente.reconstituir(7L, " ", Cpf.of("12345678900"), null, null, null, "sem-arroba", null, false);

        assertThat(cliente.getCodigo()).isEqualTo(7L);
        assertThat(cliente.isAtivo()).isFalse();
        assertDados(cliente, " ", "12345678900", null, null, null, "sem-arroba", null);
    }

    @Test
    void atualizacaoParcialNaoRevalidaCpfInvalidoJaGravado() {
        Cliente cliente = Cliente.reconstituir(7L, "Seed", Cpf.of("12345678900"), null, null, null, null, null, true);

        cliente.atualizarDadosParciais("Novo Nome", null, null, null, null, null, null);

        assertThat(cliente.getNome()).isEqualTo("Novo Nome");
        assertThat(cliente.getCpf()).isEqualTo(Cpf.of("12345678900"));
    }

    @Test
    void desativaOCliente() {
        Cliente cliente = clienteGravado();

        cliente.desativar();

        assertThat(cliente.isAtivo()).isFalse();
    }

    private static Cliente clienteGravado() {
        return Cliente.reconstituir(1L, "Fulano", Cpf.of(CPF), "Rua A", "10", "Centro", "fulano@email.com",
                "11999999999", true);
    }

    private static void assertRecusaNasTresOperacoes(String nome, String logradouro, String numero, String bairro,
                                                     String email, String telefone, String mensagem) {
        assertThatThrownBy(() -> new Cliente(nome, CPF, logradouro, numero, bairro, email, telefone))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(mensagem);
        Cliente cliente = clienteGravado();
        assertThatThrownBy(() -> cliente.atualizarDados(nome, CPF, logradouro, numero, bairro, email, telefone))
                .hasMessage(mensagem);
        assertThatThrownBy(() -> cliente.atualizarDadosParciais(nome, null, logradouro, numero, bairro, email, telefone))
                .hasMessage(mensagem);
        assertInalterado(cliente);
    }

    private static void assertInalterado(Cliente cliente) {
        assertDados(cliente, "Fulano", CPF, "Rua A", "10", "Centro", "fulano@email.com", "11999999999");
    }

    private static void assertDados(Cliente cliente, String nome, String cpf, String logradouro, String numero,
                                    String bairro, String email, String telefone) {
        assertThat(cliente.getNome()).isEqualTo(nome);
        assertThat(cliente.getCpf()).isEqualTo(Cpf.of(cpf));
        assertThat(cliente.getLogradouro()).isEqualTo(logradouro);
        assertThat(cliente.getNumero()).isEqualTo(numero);
        assertThat(cliente.getBairro()).isEqualTo(bairro);
        assertThat(cliente.getEmail()).isEqualTo(email);
        assertThat(cliente.getTelefone()).isEqualTo(telefone);
    }
}
