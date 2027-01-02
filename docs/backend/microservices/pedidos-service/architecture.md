# Arquitetura — pedidos

> Referências relativas à raiz do repositório. `…/` abrevia `pedidos/src/main/java/com/filipecode/icompras/pedidos/`.

## 1. Visão geral

Recebe e consulta pedidos, trata o retorno do pagamento, publica o pedido pago e registra no pedido o faturamento e o envio recebidos por Kafka. Escuta na porta `8080` e persiste no PostgreSQL. Consulta `clientes` e `produtos` por HTTP (OpenFeign).

Referências: `…/controller/`, `…/service/`, `pedidos/src/main/resources/application.yml`.

## 2. Estrutura de pacotes

| Pacote | Conteúdo | Responsabilidade |
|---|---|---|
| (raiz) | `PedidosApplication` | Inicialização Spring Boot |
| `controller` | `PedidoController`, `RecebimentoCallbackPagamentoController` | Rotas HTTP |
| `controller.dto` | `NovoPedidoDTO`, `ItemPedidoDTO`, `DadosPagamentoDTO`, `AdicionarNovoPagamentoDTO`, `RecebimentoCallbackPagamentoDTO` | Corpos de entrada |
| `controller.mappers` | `PedidoMapper`, `ItemPedidoMapper` | DTO para entidade (MapStruct); define status, data e total |
| `service` | `PedidoService`, `AtualizacaoStatusPedidoService` | Operações do pedido |
| `validator` | `PedidoValidator` | Verifica se cliente e produtos existem |
| `model`, `model.enums` | `Pedido`, `ItemPedido`, `DadosPagamento`, `ErroResposta`, `StatusPedido`, `TipoPagamento` | Entidades, objetos auxiliares e enums |
| `model.exception` | `ValidationException`, `ItemNaoEncontradoException`, `GlobalExceptionHandler` | Erros e tradução para HTTP |
| `repository` | `PedidoRepository`, `ItemPedidoRepository` | Acesso a dados (Spring Data JPA) |
| `client`, `client.dto` | `ClientesClient`, `ProdutosClient`, `ServicoBancarioClient`, `ClienteDTO`, `ProdutoDTO` | Chamadas a outros serviços e stub bancário |
| `publisher`, `publisher.representation` | `PagamentoPublisher`, `DetalhePedidoMapper`, `DetalhePedidoDTO`, `DetalheItemPedidoDTO` | Evento de pedido pago; os DTOs também são a resposta da consulta |
| `subscriber`, `subscriber.dto` | `AtualizacaoStatusPedidoSubscribe`, `AtualizacaoStatusPedidoDTO` | Consumo de faturamento e envio |
| `config` | `ClientsConfig`, `KafkaConfig`, `SpringConfig` | Feign, Kafka e `ObjectMapper` |

## 3. Componentes principais

- **`PedidoService`**: `criarPedido`, `atualizarStatusPagamento`, `adicionarNovoPagamento` e `carregarDadosCompletosPedido`. `criarPedido` e `adicionarNovoPagamento` são `@Transactional`; os outros dois não declaram transação.
- **`PedidoValidator`**: chama `clientes` e `produtos`, um item por vez.
- **`ServicoBancarioClient`**: stub. Não chama nada externo; devolve um `UUID` aleatório como chave de pagamento.
- **`PagamentoPublisher`**: serializa o pedido e envia ao tópico de pedidos pagos. Captura os erros e não os propaga.
- **`AtualizacaoStatusPedidoSubscribe`** e **`AtualizacaoStatusPedidoService#atualizarStatus`**: aplicam o status, a URL da nota e o código de rastreio recebidos.

## 4. Fluxo de execução

**Criação** (`PedidoController#criarPedido`)
1. `PedidoMapper#map` converte o corpo e define `status = REALIZADO`, `dataPedido = agora` e `total`.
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
2. `AtualizacaoStatusPedidoService` busca o pedido e altera os campos.

## 5. Dependências

Java 21, Spring Boot 3.5.0 e Spring Cloud 2025.0.0 (`pedidos/pom.xml`):

- `spring-boot-starter-web`, `-data-jpa`
- `spring-cloud-starter-openfeign`
- `spring-kafka`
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

`SpringConfig#objectMapper` define um `ObjectMapper` próprio: omite campos nulos e ignora campos desconhecidos. Ele afeta também as respostas HTTP (a consulta omite os campos nulos).

## 7. Observações técnicas

- Não há autenticação nem autorização. O cabeçalho `apiKey` do callback é exigido, mas o valor não é conferido.
- Os beans `consumerFactory` e `kafkaListener` de `KafkaConfig` não configuram endereço nem desserializadores. O `@KafkaListener` não os referencia e o consumidor em execução usou `spring.kafka.bootstrap-servers`; portanto o endereço do produtor e o do consumidor são configurados em propriedades diferentes. *A conclusão de que esses beans não são usados é inferida do código e do comportamento observado.*
- Único teste: `PedidosApplicationTests#contextLoads`, que precisa de PostgreSQL real.
- Pontos de atenção de regra de negócio estão em [MODEL.md](../../../domain/pedidos/MODEL.md#9-pontos-de-atenção).
