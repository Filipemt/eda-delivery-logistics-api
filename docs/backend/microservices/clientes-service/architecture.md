# Arquitetura — clientes

> Referências relativas à raiz do repositório. `…/` abrevia `clientes/src/main/java/com/filipecode/icompras/clientes/`.

## 1. Visão geral

Mantém o cadastro de clientes por uma API REST: criar, listar, consultar, atualizar (total e parcial) e excluir (exclusão lógica). Escuta na porta `8082` e persiste no PostgreSQL. Não chama outros microserviços.

Referências: `…/infrastructure/web/ClienteController.java`, `clientes/src/main/resources/application.yml`.

## 2. Estrutura de pacotes

Arquitetura hexagonal ([ADR 0002](../../../adr/0002-arquitetura-hexagonal-em-clientes.md)).

| Pacote | Conteúdo | Responsabilidade |
|---|---|---|
| (raiz) | `ClientesApplication` | Inicialização Spring Boot |
| `domain` | `Cliente`, `Cpf`, `FormatoEmail`, `ClienteNaoEncontradoException`, `ClienteJaExistenteException` | Regras de negócio, sem Spring ou JPA |
| `application` | `ClienteService` | Operações do cadastro, transações e verificação de CPF duplicado |
| `application.port.in` | `ClienteUseCase` | Porta de entrada, usada pelo controller |
| `application.port.out` | `ClienteRepository` | Porta de saída para persistência |
| `infrastructure.web` | `ClienteController`, `ClienteWebMapper`, `CpfValido`, `CpfValidoValidator`, `GlobalExceptionHandler`, `ErroResposta` | Rotas HTTP, conversão da resposta, validação de CPF e erros |
| `infrastructure.web.dto` | `ClienteRequest`, `ClientePatchRequest`, `ClienteResponse` | Formatos de entrada e saída; validações de campo |
| `infrastructure.persistence` | `ClienteJpaEntity`, `ClienteJpaRepository`, `ClienteRepositoryAdapter`, `ClientePersistenceMapper`, `ClienteSpecification`, `CpfConverter` | Acesso a dados (Spring Data JPA) e filtros da listagem |

A dependência aponta para dentro: `infrastructure` conhece `application` e `domain`; `application` conhece `domain`; `domain` não conhece as outras camadas. `Page` e `Pageable` do Spring Data são usados em `application`.

## 3. Componentes principais

- **`ClienteController`**: recebe as requisições em `/clientes`, aciona `@Valid` nos corpos, chama `ClienteUseCase` e define o status de sucesso.
- **`ClienteService`**: implementa `ClienteUseCase`. `salvar`, `atualizar`, `atualizarParcial` e `deletar` são `@Transactional`; `obterPorCodigo` e `listar` não declaram transação.
- **`Cliente`**: modelo de domínio. Valida os dados na criação e nas atualizações, com os mesmos critérios dos DTOs. `reconstituir` recria um cliente do banco sem validar.
- **`Cpf`**: record que remove `.` e `-` do valor ao ser criado. A criação não valida; `Cpf.isValido` aplica o critério de CPF, usado pelo domínio e pelo `@CpfValido` dos DTOs (ver [ADR 0002](../../../adr/0002-arquitetura-hexagonal-em-clientes.md)).
- **`ClienteRepositoryAdapter`**: implementa `ClienteRepository` com `ClienteJpaRepository`, convertendo entre `Cliente` e `ClienteJpaEntity`.
- **`GlobalExceptionHandler`**: trata quatro exceções (ver [api.md](api.md#3-tratamento-de-erros)).

## 4. Fluxo de execução

1. `ClienteController` recebe a requisição; nos `POST`, `PUT` e `PATCH` o corpo é validado.
2. `ClienteService` busca o cliente ativo (quando há código) e verifica o CPF (quando é novo ou mudou).
3. `Cliente` é criado ou alterado e gravado pela porta `ClienteRepository`.
4. `ClienteWebMapper` converte o resultado em `ClienteResponse`.

## 5. Dependências

Java 21 e Spring Boot 4.1.4 (`clientes/pom.xml`):

- `spring-boot-starter-webmvc`, `-data-jpa`, `-validation`, `-flyway`
- `flyway-database-postgresql` e driver `postgresql`
- MapStruct 1.6.0 e Lombok
- `spring-boot-devtools` (runtime, opcional)
- Testes: `spring-boot-starter-test`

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
- Há apenas testes unitários de domínio (`Cliente` e `Cpf`), sem Spring e sem banco. Controller, serviço, persistência e subida do contexto não têm teste automatizado.
- Pontos de atenção de regra de negócio estão em [MODEL.md](../../../domain/cliente/MODEL.md#9-pontos-de-atenção).
