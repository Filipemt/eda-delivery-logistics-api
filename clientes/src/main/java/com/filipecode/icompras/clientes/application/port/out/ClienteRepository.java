package com.filipecode.icompras.clientes.application.port.out;

import com.filipecode.icompras.clientes.domain.Cliente;
import com.filipecode.icompras.clientes.domain.Cpf;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Optional;

public interface ClienteRepository {

    /** Devolve o cliente gravado, já com o código gerado quando for novo. */
    Cliente salvar(Cliente cliente);

    Optional<Cliente> buscarAtivoPorCodigo(Long codigo);

    Page<Cliente> listarAtivos(String nome, String cpf, String email, Pageable pageable);

    /** Considera também os clientes inativos. */
    boolean existePorCpf(Cpf cpf);
}
