package com.filipecode.icompras.clientes.infrastructure.persistence;

import com.filipecode.icompras.clientes.domain.Cpf;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

// Os nomes dos atributos fazem parte da API: são os valores aceitos no parâmetro sort.
@Entity
@Table(name = "clientes")
@Getter
@Setter
public class ClienteJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "codigo")
    private Long codigo;

    @Column(name = "nome", nullable = false, length = 150)
    private String nome;

    @Column(name = "cpf", nullable = false, length = 11)
    private Cpf cpf;

    @Column(name = "logradouro", length = 100)
    private String logradouro;

    @Column(name = "numero", length = 10)
    private String numero;

    @Column(name = "bairro", length = 100)
    private String bairro;

    @Column(name = "email", length = 150)
    private String email;

    @Column(name = "telefone", length = 20)
    private String telefone;

    @Column(name = "ativo", nullable = false)
    private Boolean ativo;
}
