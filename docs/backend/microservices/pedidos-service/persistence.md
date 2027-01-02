# Persistência — pedidos

## 1. Visão geral

Spring Data JPA sobre um banco próprio. O schema não é criado pela aplicação (`ddl-auto: none`, sem Flyway): vem de `icompras-servicos/database/schema.sql`, aplicado à mão.

## 2. Banco de dados

PostgreSQL (`postgres:17.4` em `icompras-servicos/database/docker-compose.yml`), porta `5555`, database `icompraspedidos`.

O database não é criado automaticamente: o comando `create database icompraspedidos` está em `schema.sql`.

## 3. Entidades e tabelas

Tabela `pedidos`, entidade `PedidoJpaEntity`:

| Coluna | Tipo | Restrições | Atributo |
|---|---|---|---|
| `codigo` | `serial` | PK | `Long codigo` (`IDENTITY`) |
| `codigo_cliente` | `bigint` | `not null` | `Long codigoCliente` |
| `data_pedido` | `timestamp` | `not null default now()` | `LocalDateTime dataPedido` |
| `total` | `decimal(16,2)` | `not null` | `BigDecimal total` |
| `chave_pagamento` | `text` | | `String chavePagamento` |
| `observacoes` | `text` | | `String observacoes` |
| `status` | `varchar(20)` | `check` nos seis valores de `StatusPedido`; aceita nulo | `StatusPedido status` (`STRING`) |
| `codigo_rastreio` | `varchar(255)` | | `String codigoRastreio` |
| `url_nf` | `text` | | `String urlNotaFiscal` |

Tabela `item_pedido`, entidade `ItemPedidoJpaEntity`:

| Coluna | Tipo | Restrições | Atributo |
|---|---|---|---|
| `codigo` | `serial` | PK | `Long codigo` (`IDENTITY`) |
| `codigo_pedido` | `bigint` | `not null`, FK `pedidos(codigo)` | `PedidoJpaEntity pedido` (`@ManyToOne`) |
| `codigo_produto` | `bigint` | `not null` | `Long codigoProduto` |
| `quantidade` | `int` | `not null` | `Integer quantidade` |
| `valor_unitario` | `decimal(16,2)` | `not null` | `BigDecimal valorUnitario` |

- `PedidoJpaEntity.itens` é `@OneToMany(mappedBy = "pedido")`, sem cascade.
- Não são gravados, e só existem no domínio: `Pedido.dadosCliente`, `Pedido.dadosPagamento` e `ItemPedido.nome`.
- `codigo_cliente` e `codigo_produto` não têm FK: os cadastros ficam em outros bancos.

## 4. Repositórios

- `PedidoJpaRepository extends JpaRepository<PedidoJpaEntity, Long>`
- `ItemPedidoJpaRepository extends JpaRepository<ItemPedidoJpaEntity, Long>`

A aplicação usa a porta `PedidoRepository`, implementada por `PedidoRepositoryAdapter`, que converte entre entidade JPA e domínio. Num pedido já gravado, o adapter atualiza só `chave_pagamento`, `observacoes`, `status`, `codigo_rastreio` e `url_nf`.

## 5. Consultas e operações relevantes

| Operação | Uso |
|---|---|
| `PedidoJpaRepository#findById` | consulta, novo pagamento e atualização por Kafka |
| `PedidoJpaRepository#findByCodigoAndChavePagamento` | callback de pagamento |
| `ItemPedidoJpaRepository#findByPedido` | carregar os itens na consulta e no pagamento aprovado |
| `PedidoJpaRepository#save` + `ItemPedidoJpaRepository#saveAll` | criação, na mesma transação |
| `PedidoJpaRepository#save` | criação (chave), callback, novo pagamento e atualização por Kafka |

- `PedidoService#atualizarStatus` é `@Transactional`: a alteração é gravada no commit da transação.
- Não há exclusão de pedidos ou itens no código.
- Uma falha ao inserir itens desfaz o pedido; o número do `serial` é consumido, deixando lacunas.
- `total` é calculado antes do arredondamento do banco. Com mais de duas casas os valores podem não fechar: `3 × 10.005` gravou `total = 30.02` e `valor_unitario = 10.01`.

## 6. Migrações

Não há. Não existe versionamento do schema neste serviço; `schema.sql` só contém `create database` e `create table`.
