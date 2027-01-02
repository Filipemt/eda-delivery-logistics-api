package com.filipecode.icompras.produtos.infrastructure.persistence;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

// Os nomes dos atributos fazem parte da API: são os valores aceitos no parâmetro sort.
@Entity
@Table(name = "produtos")
@Getter
@Setter
public class ProdutoJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "codigo")
    private Long codigo;

    @Column(name = "nome", length = 100, nullable = false)
    private String nome;

    @Column(name = "valor_unitario", nullable = false, precision = 16, scale = 2)
    private BigDecimal valorUnitario;

    @Column(name = "ativo", nullable = false)
    private Boolean ativo;
}
