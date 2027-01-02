# Arquitetura — pedidos

> Referências relativas à raiz do repositório. `…/` abrevia `pedidos/src/main/java/com/filipecode/icompras/pedidos/`.

## 1. Visão geral

Recebe e consulta pedidos, trata o retorno do pagamento, publica o pedido pago e registra no pedido o faturamento e o envio recebidos por Kafka. Escuta na porta `8080` e persiste no PostgreSQL. Consulta `clientes` e `produtos` por HTTP (OpenFeign).

Referências: `…/domain/`, `…/application/`, `…/infrastructure/`, `pedidos/src/main/resources/application.yml`.

## 2. Estrutura de pacotes

Arquitetura hexagonal ([ADR 0005](../../../adr/0005-arquitetura-hexagonal-em-pedidos.md)).

| Pacote | Conteúdo | Responsabilidade |
|---|---|---|
| (raiz) | `PedidosApplication` | Inicialização Spring Boot |
| `domain` | `Pedido`, `ItemPedido`, `DadosCliente`, `DadosPagamento`, `StatusPedido`, `TipoPagamento`, `PedidoNaoEncontradoException` | Agregado e regras, sem Spring, JPA ou Jackson |
| `application` | `PedidoService`, `PedidoValidator`, `ValidationException` | Operações do pedido e transações |
| `application.port.in` | `PedidoUseCase` | Porta de entrada |
| `application.port.out` | `PedidoRepository`, `ClientesGateway`, `ProdutosGateway`, `PagamentoGateway`, `PedidoPagoPublisher`, `ProdutoCadastrado`, exceções de cadastro não encontrado | Portas de saída |
| `infrastructure.web` | controllers, `dto`, `PedidoWebMapper`, `GlobalExceptionHandler`, `ErroResposta` | HTTP |
| `infrastructure.kafka` | `PagamentoPublisher`, `AtualizacaoStatusPedidoSubscribe`, `dto` | Publicação e consumo |
| `infrastructure.representation` | `DetalhePedidoDTO`, `DetalheItemPedidoDTO`, `DetalhePedidoMapper` | Resposta da consulta e evento de pedido pago |
| `infrastructure.feign` | `ClientesClient`, `ProdutosClient`, adapters, `dto` | Chamadas a `clientes` e `produtos` |
| `infrastructure.pagamento` | `ServicoBancarioClient` | Stub bancário |
| `infrastructure.persistence` | `PedidoJpaEntity`, `ItemPedidoJpaEntity`, repositórios Spring Data, `PedidoRepositoryAdapter` | Acesso a dados |
| `infrastructure.config` | `ClientsConfig`, `KafkaConfig`, `CompatibilidadeHttpConfig`, `CorsSemConfiguracaoProcessor` | Feign, Kafka e respostas HTTP mantidas como antes do Boot 4 |

## 3. Componentes principais

- **`PedidoService`**: implementa `PedidoUseCase`, com cinco operações:
  - `criarPedido` (`@Transactional`);
  - `adicionarNovoPagamento` (`@Transactional`);
  - `atualizarStatus` (`@Transactional`);
  - `atualizarStatusPagamento` (sem transação: o evento é publicado antes de o status ser gravado);
  - `carregarDadosCompletosPedido` (sem transação).
- **`PedidoValidator`**: chama `clientes` e `produtos`, um item por vez.
- **`ServicoBancarioClient`**: stub. Não chama nada externo; devolve um `UUID` aleatório como chave de pagamento.
- **`PagamentoPublisher`**: serializa o pedido e envia ao tópico de pedidos pagos. Captura os erros e não os propaga.
- **`AtualizacaoStatusPedidoSubscribe`** e **`Pedido#atualizarStatus`**: aplicam o status, a URL da nota e o código de rastreio recebidos.

## 4. Fluxo de execução

**Criação** (`PedidoController#criarPedido`)
1. `PedidoWebMapper` converte o corpo e `Pedido#criar` define `status = REALIZADO`, `dataPedido = agora` e `total`.
2. `PedidoValidator#validar` consulta o cliente e cada produto.
3. Grava o pedido e os itens.
4. Obtém a chave de pagamento no stub; ela é gravada no commit.
5. Responde com o código do pedido.

**Retorno do pagamento** (`RecebimentoCallbackPagamentoController`)
1. Busca o pedido por código e chave.
2. Se `status = true`: marca `PAGO`, carrega cliente, itens e nomes dos produtos, publica o evento e grava.
3. Se `status = false`: marca `ERRO_PAGAMENTO`, grava as observações.

**Atualizações por Kafka**
1. `AtualizacaoStatusPedidoSubscribe` lê a mensagem dos tópicos de faturados e enviados.
2. `PedidoService#atualizarStatus` busca o pedido, e `Pedido#atualizarStatus` altera os campos.

## 5. Dependências

Java 21, Spring Boot 4.1.4 e Spring Cloud 2025.1.6 (`pedidos/pom.xml`):

- `spring-boot-starter-webmvc`, `-data-jpa`
- `spring-cloud-starter-openfeign`
- `spring-boot-starter-kafka`
- driver `postgresql`
- MapStruct 1.6.0 e Lombok
- Testes: `spring-boot-starter-test`

Não há dependência de segurança, Bean Validation, Flyway, Actuator ou circuit breaker.

## 6. Configurações

`pedidos/src/main/resources/application.yml`:

| Propriedade | Valor |
|---|---|
| `server.port` | `8080` |
| `spring.datasource.url` | `jdbc:postgresql://localhost:5555/icompraspedidos` |
| `spring.datasource.username` / `password` | fixos no arquivo (valores de desenvolvimento local) |
| `spring.jpa.hibernate.ddl-auto` | `none` |
| `spring.jpa.show-sql` / `format_sql` | `true` |
| `spring.kafka.bootstrap-servers` | `http://localhost:29092` (usado pelo consumidor) |
| `spring.kafka.consumer.group-id` | `icompras-atualizacao-pedido` |
| `spring.kafka.consumer.auto-offset-reset` | `earliest` |
| `icompras.config.kafka.server-url` | `http://localhost:29092` (usado pelo produtor, em `KafkaConfig`) |
| `icompras.config.kafka.topics.*` | `icompras.pedidos-pagos`, `icompras.pedidos-faturados`, `icompras.pedidos-enviados` |
| `icompras.pedidos.clients.produtos.url` | `http://localhost:8081/produtos` |
| `icompras.pedidos.clients.clientes.url` | `http://localhost:8082/clientes` |

Não há perfis Spring nem configurações por ambiente.

O JSON usa o Jackson 3 (`JsonMapper` do Spring Boot), configurado em `spring.jackson` para se comportar como o Jackson 2: `use-jackson2-defaults`, omissão de campos nulos (`default-property-inclusion: non_null`), campos desconhecidos ignorados e datas como número (o `timestamp` das respostas de erro). A leitura é limitada a 1000 níveis de aninhamento e 20.000.000 de caracteres por string (`spring.jackson.factory.constraints.read`). Vale para HTTP, Feign e Kafka.

Não há CORS configurado: o preflight é recusado com `403` e o `TRACE` responde `405` sem corpo, como no Spring Boot 3.5 (`CompatibilidadeHttpConfig`).

## 7. Observações técnicas

- Não há autenticação nem autorização. O cabeçalho `apiKey` do callback é exigido, mas o valor não é conferido.
- Os beans `consumerFactory` e `kafkaListener` de `KafkaConfig` não configuram endereço nem desserializadores. O `@KafkaListener` não os referencia e o consumidor em execução usou `spring.kafka.bootstrap-servers`; portanto o endereço do produtor e o do consumidor são configurados em propriedades diferentes. *A conclusão de que esses beans não são usados é inferida do código e do comportamento observado.*
- Os testes são só unitários de domínio (`PedidoTest`, `ItemPedidoTest`); não precisam de infraestrutura. Web, Kafka, Feign, persistência e subida do contexto não têm teste automatizado.
- Pontos de atenção de regra de negócio estão em [MODEL.md](../../../domain/pedidos/MODEL.md#9-pontos-de-atenção).
