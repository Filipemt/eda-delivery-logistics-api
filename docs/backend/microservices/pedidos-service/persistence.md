# Persistência — pedidos

## 1. Visão geral

Spring Data JPA sobre um banco próprio. O schema não é criado pela aplicação (`ddl-auto: none`, sem Flyway): vem de `icompras-servicos/database/schema.sql`, aplicado à mão.

## 2. Banco de dados

PostgreSQL (`postgres:17.4` em `icompras-servicos/database/docker-compose.yml`), porta `5555`, database `icompraspedidos`.

O database não é criado automaticamente: o comando `create database icompraspedidos` está em `schema.sql`.

## 3. Entidades e tabelas

Tabela `pedidos`, entidade `Pedido`:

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

Tabela `item_pedido`, entidade `ItemPedido`:

| Coluna | Tipo | Restrições | Atributo |
|---|---|---|---|
| `codigo` | `serial` | PK | `Long codigo` (`IDENTITY`) |
| `codigo_pedido` | `bigint` | `not null`, FK `pedidos(codigo)` | `Pedido pedido` (`@ManyToOne`) |
| `codigo_produto` | `bigint` | `not null` | `Long codigoProduto` |
| `quantidade` | `int` | `not null` | `Integer quantidade` |
| `valor_unitario` | `decimal(16,2)` | `not null` | `BigDecimal valorUnitario` |

- `Pedido.itens` é `@OneToMany(mappedBy = "pedido")`, sem cascade.
- Não são gravados (`@Transient`): `Pedido.dadosCliente`, `Pedido.dadosPagamento` e `ItemPedido.nome`.
- `codigo_cliente` e `codigo_produto` não têm FK: os cadastros ficam em outros bancos.

## 4. Repositórios

- `PedidoRepository extends JpaRepository<Pedido, Long>`
- `ItemPedidoRepository extends JpaRepository<ItemPedido, Long>`

## 5. Consultas e operações relevantes

| Operação | Uso |
|---|---|
| `PedidoRepository#findById` | consulta, novo pagamento e atualização por Kafka |
| `PedidoRepository#findByCodigoAndChavePagamento` | callback de pagamento |
| `ItemPedidoRepository#findByPedido` | carregar os itens na consulta e no pagamento aprovado |
| `PedidoRepository#save` + `ItemPedidoRepository#saveAll` | criação, na mesma transação |
| `PedidoRepository#save` | callback e novo pagamento |

- `AtualizacaoStatusPedidoService#atualizarStatus` não chama `save`: a alteração é gravada no commit da transação.
- Não há exclusão de pedidos ou itens no código.
- Uma falha ao inserir itens desfaz o pedido; o número do `serial` é consumido, deixando lacunas.
- `total` é calculado antes do arredondamento do banco. Com mais de duas casas os valores podem não fechar: `3 × 10.005` gravou `total = 30.02` e `valor_unitario = 10.01`.

## 6. Migrações

Não há. Não existe versionamento do schema neste serviço; `schema.sql` só contém `create database` e `create table`.
