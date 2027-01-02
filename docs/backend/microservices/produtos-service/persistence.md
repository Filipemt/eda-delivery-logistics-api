# Persistência — produtos

## 1. Visão geral

Spring Data JPA sobre um banco próprio. O schema é criado e versionado pelo Flyway; o Hibernate não gera DDL (`ddl-auto: none`).

## 2. Banco de dados

PostgreSQL (`postgres:17.4` em `icompras-servicos/database/docker-compose.yml`), porta `5555`, database `icomprasprodutos`.

O comando `create database icomprasprodutos` está em `icompras-servicos/database/schema.sql`; o serviço não cria o database. O compose define `POSTGRES_MULTIPLE_DATABASES`, mas não há no repositório script que use essa variável.

## 3. Entidades e tabelas

Tabela `produtos` (`V1__create_produto_table.sql`), entidade `Produto`:

| Coluna | Tipo | Restrições | Atributo |
|---|---|---|---|
| `codigo` | `bigserial` | PK | `Long codigo` (`IDENTITY`) |
| `nome` | `varchar(100)` | `not null` | `String nome` |
| `valor_unitario` | `decimal(16,2)` | `not null` | `BigDecimal valorUnitario` |
| `ativo` | `boolean` | `not null default true` | `Boolean ativo` (inicia `true`) |

Não há relacionamentos, restrição `unique` em `nome` nem `check` em `valor_unitario`.

## 4. Repositórios

`ProdutoRepository` estende `JpaRepository<Produto, Long>` e `JpaSpecificationExecutor<Produto>`.

## 5. Consultas e operações relevantes

| Operação | Uso |
|---|---|
| `findByCodigoAndAtivoTrue` | consulta, atualização e exclusão |
| `findAll(Specification, Pageable)` | listagem; `ProdutoSpecification.comFiltros` sempre inclui `ativo = true` |
| `save` | criação, atualização e exclusão lógica |

O filtro de nome gera `lower(nome) like ?`, a mesma expressão do índice GIN da `V3`. O uso efetivo dos índices pelo planejador não foi medido.

Não há `delete` físico no código do serviço.

## 6. Migrações

Em `produtos/src/main/resources/db/migration/`, com `baseline-on-migrate: true`:

| Versão | Conteúdo |
|---|---|
| `V1__create_produto_table.sql` | cria a tabela |
| `V2__seed_produto.sql` | insere 10 produtos de exemplo, todos ativos |
| `V3__add_search_indexes.sql` | cria a extensão `pg_trgm`, índice GIN em `lower(nome)` e índice parcial em `ativo` |

A `V2` é uma migração comum, sem restrição de ambiente: os dados de exemplo são inseridos em qualquer banco onde ela for aplicada.
