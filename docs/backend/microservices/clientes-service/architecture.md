# Arquitetura — clientes

> Referências relativas à raiz do repositório. `…/` abrevia `clientes/src/main/java/com/filipecode/icompras/clientes/`.

## 1. Visão geral

Mantém o cadastro de clientes por uma API REST: criar, listar, consultar, atualizar (total e parcial) e excluir (exclusão lógica). Escuta na porta `8082` e persiste no PostgreSQL. Não chama outros microserviços.

Referências: `…/controller/ClienteController.java`, `clientes/src/main/resources/application.yml`.

## 2. Estrutura de pacotes

| Pacote | Conteúdo | Responsabilidade |
|---|---|---|
| (raiz) | `ClientesApplication` | Inicialização Spring Boot |
| `controller` | `ClienteController` | Rotas HTTP |
| `controller.dto` | `ClienteRequest`, `ClientePatchRequest`, `ClienteResponse`, `FiltroCliente` | Formatos de entrada, saída e filtro; validações de campo |
| `service` | `ClienteService` | Operações do cadastro e verificação de CPF duplicado |
| `model` | `Cliente`, `ErroResposta` | Entidade JPA e formato de erro |
| `model.valueObject` | `Cpf`, `CpfConverter` | CPF normalizado e conversão para a coluna |
| `mapper` | `ClienteMapper` | Conversão entre DTOs e entidade (MapStruct) |
| `repository` | `ClienteRepository` | Acesso a dados (Spring Data JPA) |
| `specification` | `ClienteSpecification` | Filtros da listagem |
| `exception` | `ClienteNaoEncontradoException`, `ClienteJaExistenteException`, `GlobalExceptionHandler` | Erros e sua tradução para HTTP |

## 3. Componentes principais

- **`ClienteController`**: recebe as requisições em `/clientes`, aciona `@Valid` nos corpos e define o status de sucesso.
- **`ClienteService`**: executa as operações. `salvar`, `atualizar`, `atualizarParcial` e `deletar` são `@Transactional`; `obterPorCodigo` e `listar` não declaram transação.
- **`Cliente`**: entidade com os métodos `atualizarDados`, `atualizarDadosParciais` e `desativar`.
- **`Cpf`**: record que remove `.` e `-` do valor ao ser criado. Não valida dígitos verificadores; a validação é feita por `@CPF` nos DTOs.
- **`GlobalExceptionHandler`**: trata quatro exceções (ver [api.md](api.md#3-tratamento-de-erros)).

## 4. Fluxo de execução

1. `ClienteController` recebe a requisição; nos `POST`, `PUT` e `PATCH` o corpo é validado.
2. `ClienteService` busca o cliente ativo (quando há código) e verifica o CPF (quando é novo ou mudou).
3. A entidade é alterada e gravada por `ClienteRepository`.
4. `ClienteMapper` converte o resultado em `ClienteResponse`.

## 5. Dependências

Java 21 e Spring Boot 4.1.0 (`clientes/pom.xml`):

- `spring-boot-starter-webmvc`, `-data-jpa`, `-validation`, `-flyway`
- `flyway-database-postgresql` e driver `postgresql`
- MapStruct 1.6.0 e Lombok
- `spring-boot-devtools` (runtime, opcional)
- Testes: `spring-boot-starter-data-jpa-test`, `spring-boot-starter-webmvc-test`

Não há dependência de segurança, Kafka, Feign ou Actuator.

## 6. Configurações

`clientes/src/main/resources/application.yml`:

| Propriedade | Valor |
|---|---|
| `server.port` | `8082` |
| `spring.datasource.url` | `jdbc:postgresql://localhost:5555/icomprasclientes` |
| `spring.datasource.username` / `password` | fixos no arquivo (valores de desenvolvimento local) |
| `spring.jpa.hibernate.ddl-auto` | `none` |
| `spring.jpa.show-sql` / `format_sql` | `true` |
| `spring.flyway.baseline-on-migrate` | `true` |

Não há perfis Spring nem configurações por ambiente no serviço.

## 7. Observações técnicas

- Não há autenticação nem autorização em nenhuma rota.
- Testes existentes: controller, service, entidade/`Cpf`, specification (integração) e carga de contexto. Os dois últimos precisam de PostgreSQL real; não usam Testcontainers.
- Pontos de atenção de regra de negócio estão em [MODEL.md](../../../domain/cliente/MODEL.md#9-pontos-de-atenção).
