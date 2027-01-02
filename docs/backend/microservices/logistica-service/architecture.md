# Arquitetura — logistica

> Referências relativas à raiz do repositório. `…/` abrevia `logistica/src/main/java/com/filipecode/icompras/logistica/`.

## 1. Visão geral

Consome o evento de pedido faturado no Kafka, gera um código de rastreio e publica o evento de pedido enviado. Não tem banco de dados nem rotas HTTP próprias.

Referências: `…/subscriber/FaturamentoSubscriber.java`, `…/service/EnvioPedidoService.java`, `…/publisher/EnvioPedidoPublisher.java`.

## 2. Estrutura de pacotes

| Pacote | Conteúdo | Responsabilidade |
|---|---|---|
| (raiz) | `LogisticaApplication` | Inicialização Spring Boot |
| `config` | `KafkaConfig` | Beans de Kafka e `ObjectMapper` |
| `subscriber` | `FaturamentoSubscriber` | Consumo do tópico de pedidos faturados |
| `subscriber.dtos` | `AtualizacaoFaturamentoDTO` | Contrato de entrada |
| `service` | `EnvioPedidoService` | Gera o código de rastreio e monta o evento de envio |
| `publisher` | `EnvioPedidoPublisher` | Serializa e publica no tópico de pedidos enviados |
| `model.enums` | `StatusPedido` | Status `FATURADO` e `ENVIADO` |
| `model.enums.model` | `AtualizacaoEnvioPedido` | Contrato de saída |

O record `AtualizacaoEnvioPedido` fica no pacote `model.enums.model`, dentro do pacote de enums.

## 3. Componentes principais

- **`FaturamentoSubscriber#listen`**: recebe a mensagem como `String`, converte com `ObjectMapper` e chama o serviço com `codigo` e `urlNotaFiscal`. Captura qualquer `Exception` e registra em log.
- **`EnvioPedidoService#enviar`**: gera o código de rastreio e cria `AtualizacaoEnvioPedido` com status `ENVIADO`. O parâmetro `urlNotaFiscal` é recebido e não é usado.
- **`EnvioPedidoService#gerarCodigoRastreio`**: `BR` + duas letras de `A` a `Z` + número de 9 dígitos (`100000000` a `999999999`), com `java.util.Random`. Não há verificação de unicidade.
- **`EnvioPedidoPublisher#enviar`**: serializa em JSON e chama `KafkaTemplate.send` com a chave fixa `Dados pedido enviado`. Captura qualquer `Exception`.

## 4. Fluxo de execução

1. `FaturamentoSubscriber` consome uma mensagem de `icompras.pedidos-faturados`.
2. O JSON vira `AtualizacaoFaturamentoDTO`.
3. `EnvioPedidoService` gera o código de rastreio.
4. `EnvioPedidoPublisher` publica em `icompras.pedidos-enviados`.

Não há validação de campos nem conferência do status recebido antes do envio. Regras do domínio: [MODEL.md](../../../domain/pedidos/MODEL.md).

## 5. Dependências

Java 21 e Spring Boot 3.5.0 (`logistica/pom.xml`):

- `spring-kafka`
- `spring-boot-starter-web`
- Lombok
- Testes: `spring-kafka-test`, `spring-boot-starter-test`

O Jackson usado em `KafkaConfig` e nos componentes chega por dependência transitiva. Não há dependência de persistência, segurança, Feign ou Actuator.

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
| `consumerFactory` | define apenas serializadores (propriedades de produtor), sem servidor nem desserializadores |
| `kafkaListener` | fábrica de listeners com nome diferente do padrão usado por `@KafkaListener` (`kafkaListenerContainerFactory`) |
| `objectMapper` | módulos `Jdk8Module` e `JavaTimeModule`, omite `null` na saída, ignora propriedades desconhecidas na entrada |

O listener não indica `containerFactory` e usa a fábrica auto-configurada do Spring Boot, com as propriedades do `application.yml`. Em execução, o consumidor apresentou servidor, `group-id`, `auto-offset-reset` e `StringDeserializer` coerentes com isso. Que `consumerFactory` e `kafkaListener` não têm uso é inferência a partir disso e do código.

## 7. Observações técnicas

- No `application.yml`, o valor é `spring.application: logistica`, e não `spring.application.name`. O nome da aplicação não aparece nos logs.
- O código de rastreio não é guardado neste serviço: depois de publicado, só existe na mensagem e nos logs.
- `spring-boot-starter-web` sobe o Tomcat na porta `8084`, sem nenhum controller.
- O único teste é `LogisticaApplicationTests#contextLoads`. Não há testes do consumo, da publicação ou do código de rastreio. O teste sobe o consumidor com o `application.yml` e passa mesmo com o Kafka inacessível (observado em execução).
- Comportamento em falhas: [integrations.md](integrations.md#6-tratamento-de-falhas).
