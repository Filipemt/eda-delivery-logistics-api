# Arquitetura — logistica

> Referências relativas à raiz do repositório. `…/` abrevia `logistica/src/main/java/com/filipecode/icompras/logistica/`.

## 1. Visão geral

Consome o evento de pedido faturado no Kafka, gera um código de rastreio e publica o evento de pedido enviado. Não tem banco de dados nem rotas HTTP próprias.

Referências: `…/infrastructure/messaging/FaturamentoSubscriber.java`, `…/application/EnvioPedidoService.java`, `…/infrastructure/messaging/EnvioPedidoKafkaPublisher.java`.

## 2. Estrutura de pacotes

Arquitetura hexagonal com DDD pragmático ([ADR 0003](../../../adr/0003-arquitetura-hexagonal-em-logistica.md)).

| Pacote | Conteúdo | Responsabilidade |
|---|---|---|
| (raiz) | `LogisticaApplication` | Inicialização Spring Boot |
| `domain` | `EnvioPedido`, `StatusPedido` | Regras do envio; sem Spring, Jackson ou infraestrutura |
| `application` | `EnvioPedidoService` | Caso de uso |
| `application.port.in` | `EnvioPedidoUseCase` | Porta de entrada, usada pelo consumidor |
| `application.port.out` | `EnvioPedidoPublisher` | Porta de saída para publicação |
| `infrastructure.messaging` | `FaturamentoSubscriber`, `EnvioPedidoKafkaPublisher` | Consumo e publicação no Kafka |
| `infrastructure.messaging.dto` | `AtualizacaoFaturamentoDTO`, `AtualizacaoEnvioPedido` | Contratos de entrada e saída |
| `infrastructure.config` | `KafkaConfig` | Beans de produtor Kafka e `JsonMapper` |

O domínio não depende das outras camadas e `application` não importa `infrastructure`. Essas fronteiras não têm verificação automática.

## 3. Componentes principais

- **`FaturamentoSubscriber#listen`**: recebe a mensagem como `String`, converte com `JsonMapper` e chama `EnvioPedidoUseCase` com o `codigo`. Captura qualquer `Exception` e registra em log.
- **`EnvioPedidoService#enviar`**: cria o `EnvioPedido` com um novo `java.util.Random` e o entrega à porta de saída.
- **`EnvioPedido#enviar`**: define o status `ENVIADO` e gera o código de rastreio (`BR` + duas letras de `A` a `Z` + número de 9 dígitos, de `100000000` a `999999999`). Não valida o código do pedido nem verifica unicidade do rastreio.
- **`EnvioPedidoKafkaPublisher#publicar`**: monta `AtualizacaoEnvioPedido`, serializa em JSON e chama `KafkaTemplate.send` com a chave fixa `Dados pedido enviado`. Captura qualquer `Exception`.

## 4. Fluxo de execução

1. `FaturamentoSubscriber` consome uma mensagem de `icompras.pedidos-faturados`.
2. O JSON vira `AtualizacaoFaturamentoDTO`.
3. `EnvioPedidoService` cria o `EnvioPedido`, que gera o código de rastreio.
4. `EnvioPedidoKafkaPublisher` publica em `icompras.pedidos-enviados`.

Não há validação de campos nem conferência do status recebido antes do envio. Regras do domínio: [MODEL.md](../../../domain/pedidos/MODEL.md).

## 5. Dependências

Java 21 e Spring Boot 4.1.4 (`logistica/pom.xml`):

- `spring-boot-starter-kafka`
- `spring-boot-starter-webmvc`
- Lombok
- Testes: `spring-boot-starter-test`

O Jackson 3 (`tools.jackson`) usado em `KafkaConfig` e nos componentes chega por dependência transitiva. Não há dependência de persistência, segurança, Feign ou Actuator.

## 6. Configurações

`logistica/src/main/resources/application.yml`:

| Propriedade | Valor |
|---|---|
| `server.port` | `8084` |
| `spring.kafka.bootstrap-servers` | `http://localhost:29092` |
| `spring.kafka.consumer.group-id` | `icompras-logistica` |
| `spring.kafka.consumer.auto-offset-reset` | `earliest` |
| `icompras.config.kafka.topics.pedidos-faturados` | `icompras.pedidos-faturados` |
| `icompras.config.kafka.topics.pedidos-enviados` | `icompras.pedidos-enviados` |

Não há perfis Spring nem arquivos de configuração por ambiente.

`KafkaConfig` declara:

| Bean | Situação |
|---|---|
| `producerFactory` e `kafkaTemplate` | usados na publicação; só definem servidor e serializadores |
| `jsonMapper` | parte dos padrões do Jackson 2, limita a leitura a 1000 níveis de aninhamento e 20.000.000 de caracteres por string, omite `null` na saída e ignora propriedades desconhecidas na entrada |

O consumidor usa a fábrica auto-configurada do Spring Boot, com as propriedades do `application.yml`.

Os padrões do Jackson 2 mantêm o que o serviço já aceitava. Conferido em execução: a saída segue a ordem dos campos do record; texto numérico e número decimal são aceitos em `codigo`; `codigo` vazio vira `null`; `statusPedido` numérico é lido pela posição no enum; conteúdo após o primeiro objeto JSON é ignorado.

## 7. Observações técnicas

- No `application.yml`, o valor é `spring.application: logistica`, e não `spring.application.name`. O nome da aplicação não aparece nos logs.
- O código de rastreio não é guardado neste serviço: depois de publicado, só existe na mensagem e nos logs.
- `spring-boot-starter-webmvc` sobe o Tomcat na porta `8084`, sem nenhum controller.
- Há só testes unitários de domínio (`EnvioPedidoTest`). Consumo, publicação, serialização e subida do contexto não têm teste automatizado.
- Comportamento em falhas: [integrations.md](integrations.md#6-tratamento-de-falhas).
