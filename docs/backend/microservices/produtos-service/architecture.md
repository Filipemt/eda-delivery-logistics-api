# Arquitetura — produtos

> Referências relativas à raiz do repositório. `…/` abrevia `produtos/src/main/java/com/filipecode/icompras/produtos/`.

## 1. Visão geral

Mantém o cadastro de produtos por uma API REST: criar, listar, consultar, atualizar (total e parcial) e excluir (exclusão lógica). Escuta na porta `8081` e persiste no PostgreSQL. Não chama outros microserviços.

Referências: `…/controller/ProdutoController.java`, `produtos/src/main/resources/application.yml`.

## 2. Estrutura de pacotes

| Pacote | Conteúdo | Responsabilidade |
|---|---|---|
| (raiz) | `ProdutosApplication` | Inicialização Spring Boot |
| `controller` | `ProdutoController` | Rotas HTTP |
| `controller.dto` | `ProdutoRequest`, `ProdutoPatchRequest`, `ProdutoResponse`, `FiltroProduto` | Formatos de entrada, saída e filtro; validações de campo |
| `service` | `ProdutoService` | Operações do cadastro |
| `model` | `Produto`, `ErroResposta` | Entidade JPA e formato de erro |
| `mapper` | `ProdutoMapper` | Conversão entre DTOs e entidade (MapStruct) |
| `repository` | `ProdutoRepository` | Acesso a dados (Spring Data JPA) |
| `specification` | `ProdutoSpecification` | Filtros da listagem |
| `exception` | `ProdutoNaoEncontradoException`, `GlobalExceptionHandler` | Erros e sua tradução para HTTP |

## 3. Componentes principais

- **`ProdutoController`**: recebe as requisições em `/produtos`, aciona `@Valid` nos corpos e define o status de sucesso.
- **`ProdutoService`**: executa as operações. `salvar`, `atualizar`, `atualizarParcial` e `deletar` são `@Transactional`; `obterPorCodigo` e `listar` não declaram transação.
- **`Produto`**: entidade com os métodos `atualizarDados`, `atualizarDadosParciais` e `desativar`. Usa `@Data` (Lombok).
- **`ProdutoMapper`**: `toEntity` e `toResponse`, com `unmappedTargetPolicy = IGNORE`.
- **`GlobalExceptionHandler`**: trata três exceções (ver [api.md](api.md#3-tratamento-de-erros)).

## 4. Fluxo de execução

1. `ProdutoController` recebe a requisição; nos `POST`, `PUT` e `PATCH` o corpo é validado.
2. `ProdutoService` busca o produto ativo, quando há código.
3. A entidade é criada ou alterada e gravada por `ProdutoRepository`.
4. `ProdutoMapper` converte a entidade em `ProdutoResponse`.

## 5. Dependências

Java 21 e Spring Boot 4.1.0 (`produtos/pom.xml`):

- `spring-boot-starter-webmvc`, `-data-jpa`, `-validation`, `-flyway`
- `flyway-database-postgresql` e driver `postgresql`
- MapStruct 1.6.0 e Lombok
- `spring-boot-devtools` (runtime, opcional)
- Testes: `spring-boot-starter-data-jpa-test`, `spring-boot-starter-webmvc-test`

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
- Testes existentes: controller, service, entidade, specification (integração) e carga de contexto (25 testes). Os dois últimos precisam de PostgreSQL real; não usam Testcontainers.
- A listagem devolve o `PageImpl` do Spring diretamente; em execução, o Spring avisa no log que a estrutura desse JSON não tem garantia de estabilidade.
- `Produto` não tem controle de versão (`@Version`).
- Pontos de atenção de regra de negócio estão em [MODEL.md](../../../domain/produtos/MODEL.md#9-pontos-de-atenção).
