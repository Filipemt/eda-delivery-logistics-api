# ADR 0001 — Arquitetura hexagonal e DDD pragmático em produtos

- **Status:** aceito
- **Data:** 2027-01-01
- **Escopo:** microserviço `produtos`

## Contexto

A entidade JPA era também o modelo de negócio, o serviço dependia dos DTOs HTTP e as regras de nome e valor existiam só nas anotações dos DTOs. A expectativa é que o produto cresça.

## Decisão

- Três camadas: `domain`, `application` e `infrastructure` (`web` e `persistence`).
- `Produto` não tem anotação de Spring ou JPA; o mapeamento fica em `ProdutoJpaEntity`.
- Porta de entrada `ProdutoUseCase` e porta de saída `ProdutoRepository`. A aplicação não recebe DTOs HTTP.
- `Page` e `Pageable` do Spring Data são permitidos em `application`.
- As invariantes ficam em `Produto`, e os DTOs mantêm Bean Validation para a resposta de erro HTTP não mudar.
- A reconstituição a partir do banco não valida.
- Sem factories, domain services, Value Object para o valor ou outras interfaces.
- Contrato HTTP, schema e migrations não mudam, inclusive os comportamentos registrados em [MODEL.md](../domain/produtos/MODEL.md#9-pontos-de-atenção).
- Os testes anteriores foram removidos; por ora há apenas testes unitários de domínio.

## Consequências

- O domínio é testável sem Spring e sem banco.
- Há duas classes para o produto e um mapper entre elas.
- As regras de nome e valor estão em dois lugares (domínio e DTOs) e precisam mudar juntas.
- Os nomes dos atributos de `ProdutoJpaEntity` fazem parte da API, pelo parâmetro `sort`.
- Controller, serviço, persistência e subida do contexto ficam sem teste automatizado.
