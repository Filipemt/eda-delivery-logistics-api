package com.filipecode.icompras.clientes.application.port.in;

import com.filipecode.icompras.clientes.domain.Cliente;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface ClienteUseCase {

    Cliente salvar(String nome, String cpf, String logradouro, String numero, String bairro,
                   String email, String telefone);

    Cliente obterPorCodigo(Long codigo);

    Page<Cliente> listar(String nome, String cpf, String email, Pageable pageable);

    Cliente atualizar(Long codigo, String nome, String cpf, String logradouro, String numero, String bairro,
                      String email, String telefone);

    /** Campos nulos são mantidos. */
    Cliente atualizarParcial(Long codigo, String nome, String cpf, String logradouro, String numero, String bairro,
                             String email, String telefone);

    void deletar(Long codigo);
}
