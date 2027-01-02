# ADR 0002 — Arquitetura hexagonal e DDD pragmático em clientes

- **Status:** aceito
- **Data:** 2027-01-01
- **Escopo:** microserviço `clientes`

## Contexto

A entidade JPA era também o modelo de negócio, o serviço dependia dos DTOs HTTP e as regras de campo existiam só nas anotações dos DTOs. A decisão segue a já tomada para `produtos`.

## Decisão

- Três camadas: `domain`, `application` e `infrastructure` (`web` e `persistence`).
- `Cliente` e `Cpf` não têm anotação de Spring ou JPA; o mapeamento fica em `ClienteJpaEntity` e `CpfConverter`.
- Porta de entrada `ClienteUseCase` e porta de saída `ClienteRepository`. A aplicação não recebe DTOs HTTP.
- `Page` e `Pageable` do Spring Data são permitidos em `application`.
- As invariantes ficam em `Cliente`, e os DTOs mantêm Bean Validation para a resposta de erro HTTP não mudar.
- O domínio não depende do Hibernate Validator: os critérios de `@CPF` e `@Email` são repetidos em `Cpf` e `FormatoEmail`.
- `hibernate-validator.version` fica fixado em `9.1.0.Final`, a versão do Spring Boot 4.1.0. O Boot 4.1.4 traz a 9.1.6, e a partir de pelo menos a 9.1.3 o `@CPF` recusa o CPF só com hífen (`XXXXXXXXX-XX`), aceito pela API. `Cpf.isValido` segue o critério da 9.1.0.
- A criação de um `Cpf` só normaliza. O banco contém CPFs inválidos e o filtro da listagem aceita qualquer texto.
- A reconstituição a partir do banco não valida.
- Sem factories, domain services ou outras interfaces.
- Contrato HTTP, schema e migrations não mudam, inclusive os comportamentos registrados em [MODEL.md](../domain/cliente/MODEL.md#9-pontos-de-atenção).
- Os testes anteriores foram removidos; por ora há apenas testes unitários de domínio.

## Consequências

- O domínio é testável sem Spring e sem banco.
- Há duas classes para o cliente e um mapper entre elas.
- As regras de campo estão em dois lugares (domínio e DTOs) e precisam mudar juntas.
- `FormatoEmail` copia o critério do Hibernate Validator 9.1.0; uma atualização da biblioteca que mude esse critério não chega sozinha ao domínio.
- O Hibernate Validator não acompanha as correções do Spring Boot. Remover a fixação exige decidir sobre o CPF só com hífen.
- Os nomes dos atributos de `ClienteJpaEntity` fazem parte da API, pelo parâmetro `sort`.
- Controller, serviço, persistência e subida do contexto ficam sem teste automatizado.
