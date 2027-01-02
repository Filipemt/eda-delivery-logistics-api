# Arquitetura — produtos

> Referências relativas à raiz do repositório. `…/` abrevia `produtos/src/main/java/com/filipecode/icompras/produtos/`.

## 1. Visão geral

Mantém o cadastro de produtos por uma API REST: criar, listar, consultar, atualizar (total e parcial) e excluir (exclusão lógica). Escuta na porta `8081` e persiste no PostgreSQL. Não chama outros microserviços.

Referências: `…/infrastructure/web/ProdutoController.java`, `produtos/src/main/resources/application.yml`.

## 2. Estrutura de pacotes

Arquitetura hexagonal com DDD pragmático ([ADR 0001](../../../adr/0001-arquitetura-hexagonal-em-produtos.md)).

| Pacote | Conteúdo | Responsabilidade |
|---|---|---|
| (raiz) | `ProdutosApplication` | Inicialização Spring Boot |
| `domain` | `Produto`, `ProdutoNaoEncontradoException` | Regras e invariantes; sem Spring, Jakarta ou infraestrutura |
| `application` | `ProdutoService` | Casos de uso e transações |
| `application.port.in` | `ProdutoUseCase` | Porta de entrada, usada pelo controller |
| `application.port.out` | `ProdutoRepository` | Porta de saída para persistência |
| `infrastructure.web` | `ProdutoController`, `ProdutoWebMapper`, `ErroResposta`, `GlobalExceptionHandler` | Rotas HTTP, conversão para resposta e tradução de erros |
| `infrastructure.web.dto` | `ProdutoRequest`, `ProdutoPatchRequest`, `ProdutoResponse` | Formatos de entrada e saída; validações de campo |
| `infrastructure.persistence` | `ProdutoJpaEntity`, `ProdutoJpaRepository`, `ProdutoRepositoryAdapter`, `ProdutoPersistenceMapper`, `ProdutoSpecification` | Implementação da porta de saída com Spring Data JPA |

O domínio não depende das outras camadas e `application` não importa `infrastructure`. `Page` e `Pageable` do Spring Data são usados em `application`. Essas fronteiras não têm verificação automática.

## 3. Componentes principais

- **`ProdutoController`**: recebe as requisições em `/produtos`, aciona `@Valid` nos corpos, chama `ProdutoUseCase` e define o status de sucesso.
- **`ProdutoService`**: implementa `ProdutoUseCase`. `salvar`, `atualizar`, `atualizarParcial` e `deletar` são `@Transactional`; `obterPorCodigo` e `listar` não declaram transação.
- **`Produto`**: criado pelo construtor (valida) ou por `reconstituir` (não valida); altera-se por `atualizarDados`, `atualizarDadosParciais` e `desativar`. Violações lançam `IllegalArgumentException`.
- **`ProdutoRepositoryAdapter`**: converte entre `Produto` e `ProdutoJpaEntity` e delega a `ProdutoJpaRepository`.
- **`ProdutoWebMapper`** (MapStruct): `toResponse`, com `unmappedTargetPolicy = IGNORE`.
- **`GlobalExceptionHandler`**: trata três exceções (ver [api.md](api.md#3-tratamento-de-erros)). `IllegalArgumentException` não é tratada: os DTOs barram antes as entradas que o domínio recusaria.

## 4. Fluxo de execução

1. `ProdutoController` recebe a requisição; nos `POST`, `PUT` e `PATCH` o corpo é validado.
2. `ProdutoService` busca o produto ativo pela porta de saída, quando há código.
3. O `Produto` é criado ou alterado e gravado; o adapter devolve o produto salvo, com o código.
4. `ProdutoWebMapper` converte o `Produto` em `ProdutoResponse`.

## 5. Dependências

Java 21 e Spring Boot 4.1.4 (`produtos/pom.xml`):

- `spring-boot-starter-webmvc`, `-data-jpa`, `-validation`, `-flyway`
- `flyway-database-postgresql` e driver `postgresql`
- MapStruct 1.6.0 e Lombok
- `spring-boot-devtools` (runtime, opcional)
- Testes: `spring-boot-starter-test`

Não há dependência de segurança, Kafka, Feign ou Actuator.

## 6. Configurações

`produtos/src/main/resources/application.yml`:

| Propriedade | Valor |
|---|---|
| `server.port` | `8081` |
| `spring.datasource.url` | `jdbc:postgresql://localhost:5555/icomprasprodutos` |
| `spring.datasource.username` / `password` | fixos no arquivo (valores de desenvolvimento local) |
| `spring.jpa.hibernate.ddl-auto` | `none` |
| `spring.jpa.show-sql` / `format_sql` | `true` |
| `spring.flyway.baseline-on-migrate` | `true` |

Não há perfis Spring nem arquivos de configuração por ambiente no serviço. `spring.jpa.open-in-view` não é declarado e fica no padrão (ativo; o Spring avisa no log de inicialização).

## 7. Observações técnicas

- Não há autenticação nem autorização em nenhuma rota.
- Testes existentes: apenas unitários de domínio (`domain/ProdutoTest`), sem Spring nem banco. Não há testes de controller, serviço, persistência ou carga de contexto.
- A listagem devolve o `PageImpl` do Spring diretamente; em execução, o Spring avisa no log que a estrutura desse JSON não tem garantia de estabilidade.
- `ProdutoJpaEntity` não tem controle de versão (`@Version`).
- Pontos de atenção de regra de negócio estão em [MODEL.md](../../../domain/produtos/MODEL.md#9-pontos-de-atenção).
