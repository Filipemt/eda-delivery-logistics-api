package com.filipecode.icompras.clientes.application;

import com.filipecode.icompras.clientes.application.port.in.ClienteUseCase;
import com.filipecode.icompras.clientes.application.port.out.ClienteRepository;
import com.filipecode.icompras.clientes.domain.Cliente;
import com.filipecode.icompras.clientes.domain.ClienteJaExistenteException;
import com.filipecode.icompras.clientes.domain.ClienteNaoEncontradoException;
import com.filipecode.icompras.clientes.domain.Cpf;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ClienteService implements ClienteUseCase {

    private final ClienteRepository clienteRepository;

    @Override
    @Transactional
    public Cliente salvar(String nome, String cpf, String logradouro, String numero, String bairro,
                          String email, String telefone) {
        Cliente cliente = new Cliente(nome, cpf, logradouro, numero, bairro, email, telefone);
        validarCpfUnico(cliente.getCpf());
        return clienteRepository.salvar(cliente);
    }

    @Override
    public Cliente obterPorCodigo(Long codigo) {
        return buscarCliente(codigo);
    }

    @Override
    public Page<Cliente> listar(String nome, String cpf, String email, Pageable pageable) {
        return clienteRepository.listarAtivos(nome, cpf, email, pageable);
    }

    @Override
    @Transactional
    public Cliente atualizar(Long codigo, String nome, String cpf, String logradouro, String numero, String bairro,
                             String email, String telefone) {
        Cliente cliente = buscarCliente(codigo);
        validarCpfUnicoSeAlterado(cliente, Cpf.of(cpf));

        cliente.atualizarDados(nome, cpf, logradouro, numero, bairro, email, telefone);

        return clienteRepository.salvar(cliente);
    }

    @Override
    @Transactional
    public Cliente atualizarParcial(Long codigo, String nome, String cpf, String logradouro, String numero, String bairro,
                                    String email, String telefone) {
        Cliente cliente = buscarCliente(codigo);
        validarCpfUnicoSeAlterado(cliente, Cpf.of(cpf));

        cliente.atualizarDadosParciais(nome, cpf, logradouro, numero, bairro, email, telefone);

        return clienteRepository.salvar(cliente);
    }

    @Override
    @Transactional
    public void deletar(Long codigo) {
        Cliente cliente = buscarCliente(codigo);
        cliente.desativar();
        clienteRepository.salvar(cliente);
    }

    private Cliente buscarCliente(Long codigo) {
        return clienteRepository.buscarAtivoPorCodigo(codigo)
                .orElseThrow(() -> new ClienteNaoEncontradoException(codigo));
    }

    private void validarCpfUnico(Cpf cpf) {
        if (clienteRepository.existePorCpf(cpf)) {
            throw new ClienteJaExistenteException(cpf.valor());
        }
    }

    private void validarCpfUnicoSeAlterado(Cliente cliente, Cpf cpf) {
        if (cpf != null && !cpf.equals(cliente.getCpf())) {
            validarCpfUnico(cpf);
        }
    }
}
