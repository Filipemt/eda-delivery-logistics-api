# Persistência — clientes

## 1. Visão geral

Spring Data JPA sobre um banco próprio. O schema é criado e versionado pelo Flyway; o Hibernate não gera DDL (`ddl-auto: none`).

## 2. Banco de dados

PostgreSQL (`postgres:17.4` em `icompras-servicos/database/docker-compose.yml`), porta `5555`, database `icomprasclientes`.

O database não é criado automaticamente: o comando `create database icomprasclientes` está em `icompras-servicos/database/schema.sql`.

## 3. Entidades e tabelas

Tabela `clientes` (`V1__create_cliente_table.sql`), entidade `ClienteJpaEntity`:

| Coluna | Tipo | Restrições | Atributo |
|---|---|---|---|
| `codigo` | `bigserial` | PK | `Long codigo` (`IDENTITY`) |
| `nome` | `varchar(150)` | `not null` | `String nome` |
| `cpf` | `char(11)` | `not null`, `unique` | `Cpf cpf` |
| `logradouro` | `varchar(100)` | | `String logradouro` |
| `numero` | `varchar(10)` | | `String numero` |
| `bairro` | `varchar(100)` | | `String bairro` |
| `email` | `varchar(150)` | | `String email` |
| `telefone` | `varchar(20)` | | `String telefone` |
| `ativo` | `boolean` | `not null default true` | `Boolean ativo` (`Cliente` novo nasce `true`) |

Os nomes dos atributos são os valores aceitos no parâmetro `sort` da listagem. `ClientePersistenceMapper` converte entre a entidade e o `Cliente` do domínio; a leitura não valida os dados.

Não há relacionamentos com outras tabelas. `CpfConverter` (`autoApply = true`) grava `Cpf.valor()` e recria `Cpf` na leitura.

## 4. Repositórios

A porta `ClienteRepository` (`application/port/out`) é implementada por `ClienteRepositoryAdapter`, que usa `ClienteJpaRepository`. Este estende `JpaRepository<ClienteJpaEntity, Long>` e `JpaSpecificationExecutor<ClienteJpaEntity>`.

## 5. Consultas e operações relevantes

| Operação | Uso |
|---|---|
| `findByCodigoAndAtivoTrue` | consulta, atualização e exclusão |
| `existsByCpf` | duplicidade de CPF; **considera também os inativos** |
| `findAll(Specification, Pageable)` | listagem; `ClienteSpecification.comFiltros` sempre inclui `ativo = true` |
| `save` | criação, atualização e exclusão lógica |

Não há `delete` físico no código do serviço.

## 6. Migrações

Em `clientes/src/main/resources/db/migration/`, com `baseline-on-migrate: true`:

| Versão | Conteúdo |
|---|---|
| `V1__create_cliente_table.sql` | cria a tabela |
| `V2__seed_cliente.sql` | insere 50 clientes de exemplo (47 ativos, 3 inativos) |
| `V3__add_search_indexes.sql` | cria a extensão `pg_trgm`, índices GIN em `lower(nome)` e `lower(email)` e índice parcial em `ativo` |

A `V2` é uma migração comum, sem restrição de ambiente: os dados de exemplo são inseridos em qualquer banco onde o serviço rodar.
