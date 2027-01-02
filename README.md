# iCompras Microservices

Sistema de gerenciamento de pedidos de e-commerce construído com arquitetura de microsserviços, utilizando Apache Kafka para comunicação assíncrona entre serviços. O projeto demonstra um fluxo de pedido completo com faturamento via JasperReports e logística com geração de código de rastreio.

---

## Índice

- [Arquitetura](#arquitetura)
- [Stack Tecnológica](#stack-tecnológica)
- [Microsserviços](#microsserviços)
- [Fluxo de um Pedido](#fluxo-de-um-pedido)
- [Ciclo de Vida do Status do Pedido](#ciclo-de-vida-do-status-do-pedido)
- [Tópicos Kafka](#tópicos-kafka)
- [Contratos de Evento](#contratos-de-evento)
- [Endpoints da API](#endpoints-da-api)
- [Modelo de Erros](#modelo-de-erros)
- [Modelos de Dados](#modelos-de-dados)
- [Infraestrutura](#infraestrutura)
- [Como Executar](#como-executar)
- [Testes](#testes)
- [Estrutura do Projeto](#estrutura-do-projeto)
- [Limitações Conhecidas](#limitações-conhecidas)
- [Autor](#autor)
- [Licença](#licença)

---

## Arquitetura

```text
┌──────────┐     ┌──────────┐     ┌──────────────────┐
│ Clientes │     │ Produtos │     │  Servico Bancario│
│  :8082   │     │  :8081   │     │      (stub)      │
└────┬─────┘     └────┬─────┘     └────────┬─────────┘
     │  Feign         │  Feign                │  Chamada síncrona (in-process)
     └────────┬───────┴─────────────────────┘
              │
       ┌──────▼──────┐
       │   Pedidos   │  (Orquestrador + Producer/Consumer Kafka)
       │    :8080    │
       └──────┬──────┘
              │ Kafka: icompras.pedidos-pagos  (key: "dados")
       ┌──────▼──────┐
       │ Faturamento │  -> Geração PDF (JasperReports) -> MinIO (:9000)
       │    :8083    │
       └──────┬──────┘
              │ Kafka: icompras.pedidos-faturados  (fan-out p/ 2 grupos)
     ┌────────┴───────────────────────────────────────────┐
     │                                                  │
┌────▼──────┐                                ┌──────────▼────────┐
│ Logistica │                                │      Pedidos       │
│   :8084   │                                │ (atualiza status)  │
└────┬──────┘                                └────────────────────┘
     │ Kafka: icompras.pedidos-enviados  (key: "Dados pedido enviado")
     ▼
┌─────────────────────────────────────────────────────────────┐
│                     Pedidos                                │
│      (Consumer group: icompras-atualizacao-pedido)        │
└─────────────────────────────────────────────────────────────┘
```

> **Nota:** O "Serviço Bancário" é um **stub in-process** (`@Component ServicoBancarioClient`, que implementa a porta `PagamentoGateway`) que retorna um UUID aleatório. O recebimento de confirmação de pagamento ocorre via webhook HTTP (`POST /pedidos/callback-pagamentos`).

### Arquitetura interna dos serviços

Os cinco serviços seguem a arquitetura hexagonal, com três camadas:

| Pacote | Conteúdo | Depende de |
|---|---|---|
| `domain` | Regras de negócio, sem anotações de Spring, JPA ou Jackson | nada do serviço |
| `application` | Casos de uso e portas (`port/in`, `port/out`) | `domain` |
| `infrastructure` | Adaptadores (web, Kafka, Feign, persistência, MinIO, Jasper) e configuração | `application` e `domain` |

As decisões de cada serviço estão em [`docs/adr/`](./docs/adr/) e o detalhe dos componentes em [`docs/backend/microservices/`](./docs/backend/microservices/).

### Diagrama Visual

O projeto inclui uma imagem de arquitetura em [`arquiteura-microservices.jpg`](./arquiteura-microservices.jpg).

---

## Stack Tecnológica

| Categoria | Tecnologia |
|---|---|
| Linguagem | Java 21 |
| Framework | Spring Boot 4.1.4 |
| Build | Maven 3.9.16 |
| Message Broker | Apache Kafka (Confluent 7.2.15) |
| Coord. do Broker | Apache Zookeeper (Confluent 7.2.15) |
| Banco de Dados | PostgreSQL 17.4 |
| ORM | Spring Data JPA / Hibernate 7 |
| Migrações | Flyway 12.4.0 (apenas `clientes` e `produtos`) |
| Object Storage | MinIO (S3-compatível) |
| Geração de PDF | JasperReports 7.0.6 |
| Chamadas Síncronas | Spring Cloud OpenFeign (Spring Cloud 2025.1.6, apenas `pedidos`) |
| Mapeamento de Objetos | MapStruct 1.6.0 (apenas `clientes`, `produtos`, `pedidos`) |
| Boilerplate | Lombok 1.18.x |
| Validação | Jakarta Bean Validation + Hibernate Validator (DTOs HTTP) e invariantes no domínio |
| JSON | Jackson 3; o `faturamento` usa Jackson 2 no Kafka |
| Testes | JUnit 6 (Jupiter) e AssertJ, só de domínio |

### Versões por Serviço

| Serviço | Spring Boot | groupId | Dependências Notáveis |
|---|---|---|---|
| `clientes` | **4.1.4** | `com.filipecode.icompras` | MapStruct, Flyway, Bean Validation |
| `produtos` | **4.1.4** | `com.filipecode.icompras` | MapStruct, Flyway, Bean Validation |
| `pedidos` | **4.1.4** | `io.github.cursodsousa.icompras` | OpenFeign, MapStruct, `spring-boot-starter-kafka` |
| `faturamento` | **4.1.4** | `com.filipecode.icompras` | MinIO 8.5.17, JasperReports 7.0.6, `spring-boot-starter-kafka` |
| `logistica` | **4.1.4** | `com.filipecode.icompras` | `spring-boot-starter-kafka` |

---

## Microsserviços

| Serviço | Porta | Descrição | Banco de Dados | Tipo |
|---|---|---|---|---|
| `clientes` | 8082 | CRUD de clientes com validação de CPF (Value Object) | `icomprasclientes` | **Stateful** (JPA + Flyway) |
| `produtos` | 8081 | CRUD do catálogo de produtos com busca trigram | `icomprasprodutos` | **Stateful** (JPA + Flyway) |
| `pedidos` | 8080 | Orquestrador central — cria pedidos, valida, solicita pagamento | `icompraspedidos` | **Stateful** (JPA) |
| `faturamento` | 8083 | Gera notas fiscais em PDF e armazena no MinIO | Nenhum | **Stateless** |
| `logistica` | 8084 | Gera códigos de rastreio para envio | Nenhum | **Stateless** |
| `icompras-servicos` | — | Infraestrutura (Docker Compose) | — | **Infra** |

---

## Fluxo de um Pedido

```text
1.  Cliente cria pedido (POST /pedidos)
        └─ Body: { codigoCliente, dadosPagamento, itens[] }
2.  Pedidos valida cliente (GET /clientes/{id}) e produtos (GET /produtos/{id}) via Feign
3.  Pedidos persiste pedido + itens (status=REALIZADO, total=Σ unitário×quantidade)
4.  Pedidos solicita pagamento ao Serviço Bancário (stub) → gera chavePagamento (UUID)
5.  Sistema bancário notifica pagamento (POST /pedidos/callback-pagamentos)
        └─ Body: { codigo, chavePagamento, status:boolean, observacoes }
6.  Pedidos publica evento "pedido-pago" no Kafka (topic: icompras.pedidos-pagos)
7.  Faturamento recebe evento, gera PDF da nota fiscal (Jasper) e envia ao MinIO
8.  Faturamento publica "pedido-faturado" (topic: icompras.pedidos-faturados)
9.  Logistica recebe evento, gera código de rastreio (BR + 2 letras + 9 dígitos)
10. Logistica publica "pedido-enviado" (topic: icompras.pedidos-enviados)
11. Pedidos recebe atualização de status e persiste (FATURADO + url_nf, depois ENVIADO + rastreio)
```

### Diagrama de Sequência Resumido

```text
Cliente ──POST /pedidos──▶ Pedidos
                              │
              ┌───────────────┼───────────────┐
              ▼ (Feign)      ▼ (Feign)      ▼ (stub)
           Clientes       Produtos     ServicoBancario
              │               │               │
              └───────────────┴───────────────┘
                              │
                    [Postgres: pedidos]
                              │
             POST /pedidos/callback-pagamentos
                              │
                    status=PAGO, publish
                              │
              Kafka: icompras.pedidos-pagos
                              │
                          Faturamento
                    (Jasper -> MinIO)
                              │
              Kafka: icompras.pedidos-faturados
                              │
              ┌───────────────┴───────────────┐
              ▼                               ▼
         Logistica                        Pedidos
    (gera rastreio)              (status=FATURADO)
              │
  Kafka: icompras.pedidos-enviados
              │
           Pedidos
    (status=ENVIADO + rastreio)
```

### Fluxo de Retry (Compensação)

Se o pagamento falhar (`status=false` no callback), o pedido vai para `ERRO_PAGAMENTO`. O cliente pode então disparar uma nova tentativa:

```http
POST /pedidos/pagamentos
Content-Type: application/json

{
  "codigoPedido": 1,
  "dadosCartao": "4111111111111111",
  "tipoPagamento": "CREDIT"
}
```

Isso reseta o status para `REALIZADO`, gera uma nova `chavePagamento` e reemite o fluxo completo.

---

## Ciclo de Vida do Status do Pedido

```text
REALIZADO ──(pagamento OK)──▶ PAGO ──(NF gerada)──▶ FATURADO ──(envio)──▶ ENVIADO
    │                            │                      │                    │
    │                            │                      │                    │
    └──(pagamento falha)──▶ ERRO_PAGAMENTO            │                    │
                                  │                   │                    │
                                  └──(retry)──▶ REALIZADO                  │
                                                                            │
                          (atualizações de status via eventos) ───────────┘
```

| Status | Significado |
|---|---|
| `REALIZADO` | Pedido criado, aguardando pagamento |
| `PAGO` | Pagamento confirmado, aguardando faturamento |
| `FATURADO` | Nota fiscal gerada e armazenada no MinIO |
| `ENVIADO` | Código de rastreio gerado, pronto para expedição |
| `ERRO_PAGAMENTO` | Pagamento recusado, permite retry |
| `PREPARANDO_ENVIO` | Reservado para uso futuro (nunca emitido no fluxo atual) |

---

## Tópicos Kafka

| Tópico | Produtor | Consumidor(es) | Consumer Group | Chave | Payload |
|---|---|---|---|---|---|
| `icompras.pedidos-pagos` | `pedidos` | `faturamento` | `i-compras-faturamento` | `"dados"` (constante) | `DetalhePedidoDTO` |
| `icompras.pedidos-faturados` | `faturamento` | `logistica`, `pedidos` | `icompras-logistica`, `icompras-atualizacao-pedido` | *(sem chave)* | `AtualizacaoStatusPedidoDTO` |
| `icompras.pedidos-enviados` | `logistica` | `pedidos` | `icompras-atualizacao-pedido` | `"Dados pedido enviado"` (constante) | `AtualizacaoEnvioPedido` |

### Notas sobre Eventos

- **Sem chave de partição por pedido:** todos os eventos usam chaves constantes, então todos caem na mesma partição. Isso preserva ordenação global, mas não aproveita paralelismo por pedido.
- **Fan-out em `pedidos-faturados`:** o mesmo evento é consumido por dois grupos independentes (`logistica` e `pedidos`), cada um recebendo sua própria cópia.
- **Sem resiliência avançada:** não há `DefaultErrorHandler`, DLQ (Dead Letter Queue), retry/backoff ou guard de idempotência. Exceções são engolidas com `log.error`, e o offset é commitado mesmo em falha.
- **Sem Schema Registry:** os contratos são duplicados manualmente em cada serviço (records independentes). A tolerância a campos novos vem de ignorar propriedades desconhecidas na configuração do Jackson (`spring.jackson` em `pedidos`, `KafkaConfig` em `faturamento` e `logistica`).
- **Serialização:** `StringSerializer` / `StringDeserializer`; os payloads são JSON strings desserializados manualmente nos listeners.
- **Criação de tópicos:** não há beans `NewTopic` / `KafkaAdmin`; a criação é feita pelo broker (auto-create habilitado por padrão no Confluent).

---

## Contratos de Evento

### `icompras.pedidos-pagos`

Publicado por `pedidos` (PagamentoPublisher). Consumi por `faturamento` (PedidoPagoSubscribe).

```json
{
  "codigo": 1,
  "codigoCliente": 10,
  "nome": "Fulano de Tal",
  "cpf": "12345678909",
  "logradouro": "Rua Exemplo",
  "numero": "100",
  "bairro": "Centro",
  "email": "fulano@example.com",
  "telefone": "11999999999",
  "dataPedido": "2026-09-30",
  "total": 199.90,
  "status": "PAGO",
  "urlNotaFiscal": null,
  "codigoRastreio": null,
  "itens": [
    {
      "codigoProduto": 3,
      "nome": "Caneta",
      "quantidade": 2,
      "valorUnitario": 99.95,
      "total": 199.90
    }
  ]
}
```

> O campo `total` em cada item é **calculado** no produtor (`ItemPedido#getTotal` = `valorUnitario × quantidade`).

### `icompras.pedidos-faturados`

Publicado por `faturamento` (KafkaPublicadorPedidoFaturado). Consumi por `logistica` e `pedidos`.

```json
{
  "codigo": 1,
  "statusPedido": "FATURADO",
  "urlNotaFiscal": "http://localhost:9000/icompras.faturas/notafiscal_pedido_1.pdf?X-Amz-Algorithm=AWS4-HMAC-SHA256&X-Amz-Expires=3600&X-Amz-Signature=..."
}
```

> **Atenção:** A URL pré-assinada expira em **1 hora** (ver [Limitações Conhecidas](#limitações-conhecidas)).

### `icompras.pedidos-enviados`

Publicado por `logistica` (EnvioPedidoKafkaPublisher). Consumi por `pedidos`.

```json
{
  "codigo": 1,
  "statusPedido": "ENVIADO",
  "codigoRastreio": "BRXQ482139745"
}
```

### Formato do Código de Rastreio

Gerado por `logistica` com o padrão: `BR` + 2 letras aleatórias (A-Z) + 9 dígitos aleatórios (100000000-999999999). Exemplo: `BRXQ482139745`.

---

## Endpoints da API

### Clientes (`:8082`)

| Método | Caminho | Descrição | Status |
|---|---|---|---|
| `POST` | `/clientes` | Criar cliente (valida CPF) | `201 Created` |
| `GET` | `/clientes` | Listar clientes (filtros: `nome`, `cpf`, `email` + paginação) | `200 OK` |
| `GET` | `/clientes/{codigo}` | Buscar cliente por código | `200 OK` |
| `PUT` | `/clientes/{codigo}` | Atualizar cliente (completo) | `200 OK` |
| `PATCH` | `/clientes/{codigo}` | Atualizar cliente (parcial) | `200 OK` |
| `DELETE` | `/clientes/{codigo}` | Soft delete (`ativo=false`) | `204 No Content` |

**Parâmetros de listagem:** `?nome=&cpf=&email=&page=&size=&sort=nome,asc` (padrão: `size=20`, `sort=nome,ASC`).

**Exemplo de criação:**

```bash
curl -X POST http://localhost:8082/clientes \
  -H "Content-Type: application/json" \
  -d '{
    "nome": "Maria Oliveira",
    "cpf": "111.444.777-35",
    "logradouro": "Avenida Brasil",
    "numero": "202",
    "bairro": "Jatiúca",
    "email": "maria.oliveira@email.com",
    "telefone": "82999990002"
  }'
```

### Produtos (`:8081`)

| Método | Caminho | Descrição | Status |
|---|---|---|---|
| `POST` | `/produtos` | Criar produto | `201 Created` |
| `GET` | `/produtos` | Listar produtos (filtro: `nome` + paginação) | `200 OK` |
| `GET` | `/produtos/{codigo}` | Buscar produto por código | `200 OK` |
| `PUT` | `/produtos/{codigo}` | Atualizar produto (completo) | `200 OK` |
| `PATCH` | `/produtos/{codigo}` | Atualizar produto (parcial) | `200 OK` |
| `DELETE` | `/produtos/{codigo}` | Soft delete (`ativo=false`) | `204 No Content` |

**Parâmetros de listagem:** `?nome=&page=&size=&sort=nome,asc` (padrão: `size=20`, `sort=nome,ASC`).

**Exemplo de criação:**

```bash
curl -X POST http://localhost:8081/produtos \
  -H "Content-Type: application/json" \
  -d '{
    "nome": "Fone Bluetooth JBL",
    "valorUnitario": 249.90
  }'
```

### Pedidos (`:8080`)

| Método | Caminho | Descrição | Status |
|---|---|---|---|
| `POST` | `/pedidos` | Criar pedido (valida cliente/produtos, solicita pagamento) | `200 OK` |
| `GET` | `/pedidos/{codigo}` | Buscar pedido com dados completos (cliente + produtos) | `200 OK` / `404` |
| `POST` | `/pedidos/pagamentos` | Adicionar pagamento a pedido existente (retry) | `204 No Content` |
| `POST` | `/pedidos/callback-pagamentos` | Webhook de notificação de pagamento (header `apiKey` obrigatório) | `200 OK` |

**Exemplo de criação de pedido:**

```bash
curl -X POST http://localhost:8080/pedidos \
  -H "Content-Type: application/json" \
  -d '{
    "codigoCliente": 2,
    "dadosPagamento": {
      "dados": "4111111111111111",
      "tipoPagamento": "CREDIT"
    },
    "itens": [
      {
        "codigoProduto": 1,
        "quantidade": 2,
        "valorUnitario": 1999.99
      }
    ]
  }'
```

**Exemplo de callback de pagamento (simula o gateway):**

```bash
curl -X POST http://localhost:8080/pedidos/callback-pagamentos \
  -H "Content-Type: application/json" \
  -H "apiKey: qualquer-valor" \
  -d '{
    "codigo": 1,
    "chavePagamento": "<chave-gerada-na-criacao>",
    "status": true,
    "observacoes": "Pagamento aprovado"
  }'
```

> **Atenção:** O header `apiKey` é **lido mas nunca validado** (ver [Limitações Conhecidas](#limitações-conhecidas)).

### Faturamento (`:8083`)

| Método | Caminho | Descrição | Status |
|---|---|---|---|
| `POST` | `/bucket` | Upload de arquivo (multipart) | `200 OK` |
| `GET` | `/bucket?fileName=` | Obter URL pré-assinada | `302 Moved Permanently` |

> Esses endpoints são **genéricos** (scaffolding), não fazem parte do fluxo de pedidos. O faturamento opera predominantemente via Kafka.

---

## Modelo de Erros

Todos os serviços stateful (`clientes`, `produtos`, `pedidos`) compartilham o mesmo formato de erro:

```json
{
  "mensagem": "VALIDATION_ERROR",
  "campo": "cpf",
  "erro": "CPF inválido"
}
```

> **Atenção:** O campo `mensagem` contém um **código de erro** (não uma mensagem legível); a mensagem legível está em `erro`.

### Matriz de Erros

| Serviço | Exceção | Status | `mensagem` | `campo` |
|---|---|---|---|---|
| `clientes` | `MethodArgumentNotValidException` | `400` | `VALIDATION_ERROR` | *(nome do campo)* |
| `clientes` | `HttpMessageNotReadableException` | `400` | `VALIDATION_ERROR` | `null` |
| `clientes` | `ClienteNaoEncontradoException` | `404` | `CLIENTE_NOT_FOUND` | `codigo` |
| `clientes` | `ClienteJaExistenteException` | `409` | `CLIENTE_DUPLICADO` | `cpf` |
| `produtos` | `MethodArgumentNotValidException` | `400` | `VALIDATION_ERROR` | *(nome do campo)* |
| `produtos` | `HttpMessageNotReadableException` | `400` | `VALIDATION_ERROR` | `null` |
| `produtos` | `ProdutoNaoEncontradoException` | `404` | `PRODUTO_NOT_FOUND` | `codigo` |
| `pedidos` | `ValidationException` | `400` | `VALIDATION_ERROR` | `codigoCliente` / `codigoProduto` |
| `pedidos` | `PedidoNaoEncontradoException` | `400` | `ITEM_NOT_FOUND` | `codigoPedido` |

> **Nota:** `faturamento` e `logistica` não possuem tratamento de exceções HTTP estruturado — retornam `500` com mensagem de texto puro ou engolim exceções via log.

### Regras de Validação de Negócio

| Serviço | Regra | Erro |
|---|---|---|
| `clientes` | CPF deve ser válido (dígitos verificadores, com a máscara `000.000.000-00`, só com o hífen ou sem máscara; `@CpfValido` nos DTOs e `Cpf#isValido` no domínio) | `400 VALIDATION_ERROR` |
| `clientes` | CPF deve ser único (constraint `UNIQUE` + verificação app) | `409 CLIENTE_DUPLICADO` |
| `clientes` | CPF é normalizado (remove pontuação) antes de persistir | — |
| `clientes` | Cliente inativo (`ativo=false`) não é retornado em leituras | — |
| `produtos` | `valorUnitario` deve ser positivo (`@Positive` no DTO e validação em `Produto`) | `400 VALIDATION_ERROR` |
| `produtos` | Produto inativo (`ativo=false`) não é retornado em leituras | — |
| `pedidos` | Cliente e produtos devem existir (validação via Feign, 404 → `ValidationException`) | `400 VALIDATION_ERROR` |
| `pedidos` | `total` é calculado como `Σ (valorUnitario × quantidade)` | — |

---

## Modelos de Dados

### Clientes

```text
clientes
├── codigo          BIGSERIAL (PK)
├── nome            VARCHAR(150) NOT NULL
├── cpf             CHAR(11) UNIQUE NOT NULL
├── logradouro      VARCHAR(100)
├── numero          VARCHAR(10)
├── bairro          VARCHAR(100)
├── email           VARCHAR(150)
├── telefone        VARCHAR(20)
└── ativo           BOOLEAN DEFAULT true
```

**Índices:** GIN trigram em `lower(nome)` e `lower(email)`; índice parcial em `ativo WHERE ativo = true`; constraint `UNIQUE` em `cpf`.

### Produtos

```text
produtos
├── codigo          BIGSERIAL (PK)
├── nome            VARCHAR(100) NOT NULL
├── valor_unitario  DECIMAL(16,2) NOT NULL
└── ativo           BOOLEAN DEFAULT true
```

**Índices:** GIN trigram em `lower(nome)`; índice parcial em `ativo WHERE ativo = true`.

### Pedidos

```text
pedidos
├── codigo           SERIAL (PK)
├── codigo_cliente   BIGINT NOT NULL
├── data_pedido      TIMESTAMP DEFAULT now()
├── chave_pagamento  TEXT
├── observacoes      TEXT
├── status           VARCHAR(20) CHECK (...)
├── total            DECIMAL(16,2) NOT NULL
├── codigo_rastreio  VARCHAR(255)
└── url_nf           TEXT

item_pedido
├── codigo           SERIAL (PK)
├── codigo_pedido    BIGINT FK -> pedidos
├── codigo_produto   BIGINT NOT NULL
├── quantidade       INT NOT NULL
└── valor_unitario   DECIMAL(16,2) NOT NULL
```

**Constraint de status:** `CHECK (status IN ('REALIZADO', 'PAGO', 'FATURADO', 'ENVIADO', 'ERRO_PAGAMENTO', 'PREPARANDO_ENVIO'))`

### Migrações Flyway

Os serviços `clientes` e `produtos` usam Flyway para gerenciar o schema:

| Serviço | Migração | Descrição |
|---|---|---|
| `clientes` | `V1__create_cliente_table.sql` | Cria tabela `clientes` |
| `clientes` | `V2__seed_cliente.sql` | Insere 50 registros de exemplo |
| `clientes` | `V3__add_search_indexes.sql` | Cria índices GIN trigram e índices parciais |
| `produtos` | `V1__create_produto_table.sql` | Cria tabela `produtos` |
| `produtos` | `V2__seed_produto.sql` | Insere 10 registros de exemplo |
| `produtos` | `V3__add_search_indexes.sql` | Cria índices GIN trigram e índices parciais |

> **Atenção:** O schema de `pedidos` **não usa Flyway** — é gerado manualmente via [`icompras-servicos/database/schema.sql`](./icompras-servicos/database/schema.sql).

---

## Infraestrutura

### Serviços Docker

| Serviço | Imagem | Porta Externa | Função |
|---|---|---|---|
| PostgreSQL | `postgres:17.4` | `5555` | Banco de dados (3 databases) |
| Zookeeper | `confluentinc/cp-zookeeper:7.2.15` | `22181` | Coordenação do Kafka |
| Kafka | `confluentinc/cp-kafka:7.2.15` | `29092` | Message broker |
| Kafka UI | `provectuslabs/kafka-ui:v0.7.2` | `8090` | Visualização de tópicos |
| MinIO API | `minio/minio:RELEASE.2025-04-22T22-12-26Z` | `9000` | Object storage (notas fiscais) |
| MinIO Console | `minio/minio:RELEASE.2025-04-22T22-12-26Z` | `9001` | Console web do MinIO |

### Acessos

| Serviço | URL | Credenciais |
|---|---|---|
| Kafka UI | `http://localhost:8090` | — |
| MinIO Console | `http://localhost:9001` | `minioadmin` / `minioadmin123` |
| PostgreSQL | `localhost:5555` | `postgres` / `postgres` |

### Databases PostgreSQL

| Database | Usado por |
|---|---|
| `icomprasclientes` | Serviço `clientes` |
| `icomprasprodutos` | Serviço `produtos` |
| `icompraspedidos` | Serviço `pedidos` |

### Bucket MinIO

| Bucket | Conteúdo |
|---|---|
| `icompras.faturas` | PDFs de notas fiscais (`notafiscal_pedido_{codigo}.pdf`) |

---

## Como Executar

### Pré-requisitos

- **JDK 21** (o `faturamento` não compila com o JDK 25)
- **Docker** e **Docker Compose**
- **Maven 3.9+** (ou usar o wrapper `./mvnw` incluído)

### 1. Iniciar Infraestrutura

```bash
# Banco de dados
cd icompras-servicos/database
docker compose up -d

# Kafka + Zookeeper + Kafka UI
cd icompras-servicos/broker
docker compose up -d

# MinIO (Object Storage)
cd icompras-servicos/bucket
docker compose up -d
```

### 2. Criar Schemas dos Bancos de Dados

> **Passo obrigatório.** A imagem `postgres:17.4` não cria automaticamente os databases `icomprasprodutos`, `icomprasclientes` e `icompraspedidos`. Execute manualmente:

```bash
# Conectar ao container PostgreSQL
docker exec -it db_i_compras psql -U postgres

# Executar schema (define os 3 databases + tabelas de pedidos)
\i /caminho/para/schema.sql

# Sair
\q
```

**Alternativa** (executar o script a partir do host):

```bash
psql -h localhost -p 5555 -U postgres -f icompras-servicos/database/schema.sql
```

### 3. Iniciar Serviços (cada um em um terminal)

```bash
# Ordem de inicialização recomendada:

# 1º - Clientes (deve estar rodando antes do pedidos)
cd clientes && ./mvnw spring-boot:run

# 2º - Produtos (deve estar rodando antes do pedidos)
cd produtos && ./mvnw spring-boot:run

# 3º - Pedidos
cd pedidos && ./mvnw spring-boot:run

# 4º - Faturamento
cd faturamento && ./mvnw spring-boot:run

# 5º - Logística
cd logistica && ./mvnw spring-boot:run
```

### 4. Build dos JARs

```bash
cd <serviço> && ./mvnw clean package -DskipTests
```

### 5. Fluxo de Teste Manual (End-to-End)

```bash
# 1. Listar clientes seed (porta 8082)
curl http://localhost:8082/clientes?size=5

# 2. Listar produtos seed (porta 8081)
curl http://localhost:8081/produtos?size=5

# 3. Criar pedido (usar IDs válidos de cliente/produto)
curl -X POST http://localhost:8080/pedidos \
  -H "Content-Type: application/json" \
  -d '{
    "codigoCliente": 1,
    "dadosPagamento": {"dados": "4111111111111111", "tipoPagamento": "CREDIT"},
    "itens": [{"codigoProduto": 1, "quantidade": 2, "valorUnitario": 1999.99}]
  }'
# Resposta: 1 (código do pedido criado)

# 4. Simular callback de pagamento (substituir <CHAVE> pela chave retornada no log)
curl -X POST http://localhost:8080/pedidos/callback-pagamentos \
  -H "Content-Type: application/json" \
  -H "apiKey: test" \
  -d '{"codigo": 1, "chavePagamento": "<CHAVE>", "status": true, "observacoes": "Aprovado"}'

# 5. Aguardar processamento assíncrono (faturamento -> logistica -> pedidos)
sleep 5

# 6. Consultar pedido (status deve ser ENVIADO)
curl http://localhost:8080/pedidos/1
```

### Variáveis de Configuração

#### Clientes

| Propriedade | Valor |
|---|---|
| `server.port` | `8082` |
| `spring.datasource.url` | `jdbc:postgresql://localhost:5555/icomprasclientes` |
| `spring.datasource.username` | `postgres` |
| `spring.datasource.password` | `postgres` |
| `spring.jpa.hibernate.ddl-auto` | `none` (Flyway gerencia schema) |
| `spring.flyway.baseline-on-migrate` | `true` |

#### Produtos

| Propriedade | Valor |
|---|---|
| `server.port` | `8081` |
| `spring.datasource.url` | `jdbc:postgresql://localhost:5555/icomprasprodutos` |
| `spring.datasource.username` | `postgres` |
| `spring.datasource.password` | `postgres` |
| `spring.jpa.hibernate.ddl-auto` | `none` (Flyway gerencia schema) |
| `spring.flyway.baseline-on-migrate` | `true` |

#### Pedidos

| Propriedade | Valor |
|---|---|
| `server.port` | `8080` |
| `spring.datasource.url` | `jdbc:postgresql://localhost:5555/icompraspedidos` |
| `spring.datasource.username` | `postgres` |
| `spring.datasource.password` | `postgres` |
| `spring.kafka.bootstrap-servers` | `http://localhost:29092` |
| `spring.kafka.consumer.group-id` | `icompras-atualizacao-pedido` |
| `icompras.pedidos.clients.produtos.url` | `http://localhost:8081/produtos` |
| `icompras.pedidos.clients.clientes.url` | `http://localhost:8082/clientes` |

#### Faturamento

| Propriedade | Valor |
|---|---|
| `server.port` | `8083` |
| `spring.kafka.bootstrap-servers` | `http://localhost:29092` |
| `spring.kafka.consumer.group-id` | `icompras-faturamento` |
| `minio.url` | `http://localhost:9000` |
| `minio.access-key` | `minioadmin` |
| `minio.secret-key` | `minioadmin123` |
| `minio.bucket-name` | `icompras.faturas` |

#### Logística

| Propriedade | Valor |
|---|---|
| `server.port` | `8084` |
| `spring.kafka.bootstrap-servers` | `http://localhost:29092` |
| `spring.kafka.consumer.group-id` | `icompras-logistica` |

---

## Testes

Há somente testes unitários de domínio, com JUnit e AssertJ, sem contexto Spring. Eles não precisam de Postgres, Kafka nem MinIO.

### Cobertura por Serviço

| Serviço | Classes de teste (`src/test/java/.../domain/`) | Casos executados |
|---|---|---|
| `clientes` | `ClienteTest`, `CpfTest` | 75 |
| `produtos` | `ProdutoTest` | 24 |
| `pedidos` | `PedidoTest`, `ItemPedidoTest` | 44 |
| `faturamento` | `PedidoTest`, `ItemPedidoTest` | 4 |
| `logistica` | `EnvioPedidoTest` | 5 |

Em testes parametrizados, cada combinação de argumentos conta como um caso.

### Executar Testes

```bash
# Em cada serviço
cd <serviço> && ./mvnw test
```

Controllers, casos de uso, persistência, mensageria, integrações e a subida do contexto Spring não têm teste automatizado.

---

## Estrutura do Projeto

Os caminhos Java abaixo ficam em `<serviço>/src/main/java/com/filipecode/icompras/<serviço>/`.

```text
eda-delivery-logistics-api/
├── README.md                       # Documentação principal
├── AGENTS.md                       # Regras para agentes de código
├── arquiteura-microservices.jpg    # Diagrama de arquitetura
├── docs/
│   ├── adr/                        # Decisões de arquitetura
│   ├── backend/microservices/      # API, arquitetura, integrações e persistência
│   └── domain/                     # Modelos e glossários
│
├── clientes/                       # Microsserviço de Clientes (:8082)
│   ├── ClientesApplication.java
│   ├── domain/                     # Cliente, Cpf, FormatoEmail, exceções
│   ├── application/                # ClienteService
│   │   └── port/                   # in/ClienteUseCase, out/ClienteRepository
│   └── infrastructure/
│       ├── web/                    # ClienteController, ClienteWebMapper, CpfValido, CpfValidoValidator,
│       │                           # GlobalExceptionHandler, ErroResposta, dto/
│       └── persistence/            # ClienteJpaEntity, ClienteJpaRepository, ClienteRepositoryAdapter,
│                                   # ClientePersistenceMapper, ClienteSpecification, CpfConverter
│
├── produtos/                       # Microsserviço de Produtos (:8081)
│   ├── ProdutosApplication.java
│   ├── domain/                     # Produto, ProdutoNaoEncontradoException
│   ├── application/                # ProdutoService
│   │   └── port/                   # in/ProdutoUseCase, out/ProdutoRepository
│   └── infrastructure/
│       ├── web/                    # ProdutoController, ProdutoWebMapper, GlobalExceptionHandler, ErroResposta, dto/
│       └── persistence/            # ProdutoJpaEntity, ProdutoJpaRepository, ProdutoRepositoryAdapter,
│                                   # ProdutoPersistenceMapper, ProdutoSpecification
│
├── pedidos/                        # Microsserviço de Pedidos (:8080), orquestrador
│   ├── PedidosApplication.java
│   ├── domain/                     # Pedido, ItemPedido, DadosCliente, DadosPagamento, StatusPedido,
│   │                               # TipoPagamento, PedidoNaoEncontradoException
│   ├── application/                # PedidoService, PedidoValidator, ValidationException
│   │   └── port/                   # in/PedidoUseCase; out/PedidoRepository, ClientesGateway,
│   │                               # ProdutosGateway, PagamentoGateway, PedidoPagoPublisher
│   └── infrastructure/
│       ├── web/                    # PedidoController, RecebimentoCallbackPagamentoController,
│       │                           # PedidoWebMapper, GlobalExceptionHandler, ErroResposta, dto/
│       ├── kafka/                  # PagamentoPublisher, AtualizacaoStatusPedidoSubscribe, dto/
│       ├── feign/                  # ClientesClient, ProdutosClient, ClientesGatewayAdapter,
│       │                           # ProdutosGatewayAdapter, dto/
│       ├── pagamento/              # ServicoBancarioClient (stub)
│       ├── persistence/            # PedidoJpaEntity, ItemPedidoJpaEntity, repositórios, PedidoRepositoryAdapter
│       ├── representation/         # DetalhePedidoDTO, DetalheItemPedidoDTO, DetalhePedidoMapper
│       └── config/                 # ClientsConfig, KafkaConfig, CompatibilidadeHttpConfig, CorsSemConfiguracaoProcessor
│
├── faturamento/                    # Microsserviço de Faturamento (:8083)
│   ├── FaturamentoApplication.java
│   ├── domain/                     # Pedido, Cliente, ItemPedido, StatusPedido
│   ├── application/                # FaturamentoService, ArquivoService, Arquivo
│   │   └── port/                   # in/FaturamentoUseCase, ArquivoUseCase; out/GeradorPdfNotaFiscal,
│   │                               # ArmazenamentoArquivos, PublicadorPedidoFaturado
│   └── infrastructure/
│       ├── kafka/                  # PedidoPagoSubscribe, KafkaPublicadorPedidoFaturado, PedidoKafkaMapper, dto/
│       ├── web/                    # BucketController
│       ├── jasper/                 # JasperGeradorPdfNotaFiscal (template em src/main/resources/reports/)
│       ├── minio/                  # MinioArmazenamentoArquivos
│       └── config/                 # BucketConfig, MinioProps, KafkaConfig, XmlConverterConfig,
│                                   # CompatibilidadeHttpConfig, CorsSemConfiguracaoProcessor
│
├── logistica/                      # Microsserviço de Logística (:8084)
│   ├── LogisticaApplication.java
│   ├── domain/                     # EnvioPedido, StatusPedido
│   ├── application/                # EnvioPedidoService
│   │   └── port/                   # in/EnvioPedidoUseCase, out/EnvioPedidoPublisher
│   └── infrastructure/
│       ├── messaging/              # FaturamentoSubscriber, EnvioPedidoKafkaPublisher, dto/
│       └── config/                 # KafkaConfig
│
└── icompras-servicos/              # Infraestrutura (Docker Compose)
    ├── broker/
    │   └── docker-compose.yml      # Kafka + Zookeeper + Kafka UI
    ├── database/
    │   ├── docker-compose.yml      # PostgreSQL
    │   └── schema.sql              # Schema manual (pedidos)
    ├── bucket/
    │   └── docker-compose.yml      # MinIO
    └── src/main/resources/
        └── application.properties
```

---

## Limitações Conhecidas

Esta seção documenta problemas técnicos identificados no projeto. **Nenhum deles bloqueia a execução básica**, mas são pontos de atenção para evolução.

### Setup e Infraestrutura

| # | Limitação | Impacto |
|---|---|---|
| 1 | **Databases não são criados automaticamente.** A imagem `postgres:17.4` ignora a variável `POSTGRES_MULTIPLE_DATABASES` (convenção de imagens de terceiros). O `schema.sql` não é montado em `/docker-entrypoint-initdb.d`. | Passo **obrigatório** manual para criar os 3 databases (ver [Como Executar](#2-criar-schemas-dos-bancos-de-dados)). |
| 2 | **Bucket MinIO `icompras.faturas` não é criado automaticamente.** O `MinioArmazenamentoArquivos` assume que o bucket já existe. | Se ausente, o faturamento falha ao enviar a nota fiscal. Criar via MinIO Console (`http://localhost:9001`) ou SDK. |
| 3 | **Credenciais hardcoded no repositório** (`postgres/postgres`, `minioadmin/minioadmin123`). | Aceitável para dev local, mas precisa de externalização em produção. |

### Configuração Kafka

| # | Limitação | Impacto |
|---|---|---|
| 4 | **`bootstrap-servers` com prefixo `http://`** em `pedidos`, `faturamento` e `logistica` (`http://localhost:29092`). | O cliente Kafka **tolera e remove** o prefixo em tempo de execução, mas a configuração é incorreta e pode falhar em clientes mais estritos. Deveria ser `localhost:29092`. |
| 5 | **`group-id` divergente em `faturamento`:** o código define `groupId = "i-compras-faturamento"` (hardcoded no listener) enquanto o `application.yml` declara `icompras-faturamento`. | O `spring.kafka.consumer.group-id` é **ignorado** por esse listener. Funciona, mas é inconsistente. |
| 6 | **Chaves de partição constantes** em todos os eventos (`"dados"`, `"Dados pedido enviado"`). | Todos os eventos de todos os pedidos caem na **mesma partição**, serializando o processamento e impedindo paralelismo. |
| 7 | **Sem resiliência de mensageria:** não há `DefaultErrorHandler`, DLQ, retry/backoff ou guard de idempotência. Exceções são engolidas com log e o offset é commitado mesmo em falha. | Eventos duplicados podem gerar **notas fiscais duplicadas**; falhas são silenciosas. |
| 8 | **Sem Schema Registry:** contratos duplicados manualmente em cada serviço. | Mudanças de schema exigem replicação manual; risco de drift. Mitigado parcialmente por `FAIL_ON_UNKNOWN_PROPERTIES=false`. |

### Regras de Negócio e Consistência

| # | Limitação | Impacto |
|---|---|---|
| 9 | **`valorUnitario` do pedido não é revalidado** contra o preço real do produto no `produtos`. | Cliente pode enviar `valorUnitario: 0.01` e o pedido será aceito com esse valor. |
| 10 | **Evento publicado antes de gravar `PAGO`** em `PedidoService#atualizarStatusPagamento`, que não tem transação (sem Transactional Outbox). | Possível divergência: evento publicado e gravação no banco falha. |
| 11 | **URL pré-assinada do MinIO expira em 1 hora**, mas é persistida em `pedidos.url_nf`. | O link fica inválido 1 hora após a geração da nota fiscal. |
| 12 | **`urlNotaFiscal` é ignorado em `logistica`.** O campo é lido em `AtualizacaoFaturamentoDTO` e não é usado. | A URL da nota não é repassada no evento de envio. |
| 13 | **Header `apiKey` do webhook lido mas não validado.** | Endpoint de callback sem autenticação real. |

### Configuração e Boas Práticas

| # | Limitação | Impacto |
|---|---|---|
| 14 | **`spring.application.name` malformado:** em `logistica` é um escalar solto (`logistica`) e em `faturamento` usa `name=faturamento` (sinal de igual). | Nomes de aplicação não são registrados corretamente em logs/métricas. |
| 15 | **Sem actuator, OpenAPI/Swagger ou Spring Profiles.** | Sem endpoints `/actuator/health` para health checks; sem documentação interativa da API; sem separação de ambientes. |
| 16 | **Sem locking otimista/pessimista em `pedidos`.** Entidades sem `@Version`, sem `@Lock`. | Condição de corrida em atualizações concorrentes de status do mesmo pedido. |
| 17 | **Serviço bancário é um stub** que retorna UUID aleatório. | Não há integração real com gateway de pagamento. |
| 18 | **`nota-fiscal.jrxml` recompilado a cada evento** (`JasperCompileManager.compileReport` no loop). | Desempenho degradado sob carga; o `.jasper` pré-compilado no repositório nunca é usado. |
| 19 | **Só há testes de domínio**, nos cinco serviços. | Web, casos de uso, persistência, mensageria e integrações sem cobertura automatizada. |
| 20 | **Spring Boot `show-sql: true`** em todos os serviços stateful, sem condição de ambiente. | Logs verbosos em produção; risco de exposição de dados sensíveis nos logs. |

---

## Autor

**Filipe Mota** — [GitHub](https://github.com/Filipemt)

---

## Licença

Este projeto é apenas para fins educativos e de demonstração.
