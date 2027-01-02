# Arquitetura — faturamento

> Referências relativas à raiz do repositório. `…/` abrevia `faturamento/src/main/java/com/filipecode/icompras/faturamento/`.
> "Verificado em execução" indica comportamento observado rodando o serviço; "inferido" indica leitura do código ou do framework, sem execução.

## 1. Visão geral

Consome o evento de pedido pago, gera o PDF da nota fiscal, grava o arquivo no MinIO e publica o evento de pedido faturado com a URL do arquivo. Também expõe duas rotas HTTP de acesso direto ao bucket. Escuta na porta `8083`. Não tem banco de dados e não faz chamadas HTTP a outros microserviços.

Referências: `…/subscribe/PedidoPagoSubscribe.java`, `…/service/GeradorNotaFiscalService.java`, `…/controller/BucketController.java`, `faturamento/src/main/resources/application.yml`.

## 2. Estrutura de pacotes

| Pacote | Conteúdo | Responsabilidade |
|---|---|---|
| (raiz) | `FaturamentoApplication` | Inicialização Spring Boot |
| `subscribe` | `PedidoPagoSubscribe` | Consumo do tópico de pedidos pagos |
| `subscribe.representation` | `DetalhePedidoDTO`, `DetalheItemPedidoDTO` | Formato do evento recebido |
| `mapper` | `PedidoMapper` | Conversão do evento para o modelo interno (escrito à mão) |
| `model` | `Pedido`, `Cliente`, `ItemPedido` | Dados usados na nota; não são persistidos |
| `service` | `GeradorNotaFiscalService`, `NotaFiscalService` | Orquestração e geração do PDF |
| `bucket` | `BucketService`, `BucketFile` | Envio de arquivos e geração de URL no MinIO |
| `publisher` | `FaturamentoPublisher` | Publicação do pedido faturado |
| `dtos`, `dtos.enums` | `AtualizacaoStatusPedidoDTO`, `StatusPedido` | Formato do evento publicado |
| `controller` | `BucketController` | Rotas `/bucket` |
| `config`, `config.props` | `KafkaConfig`, `BucketConfig`, `MinioProps` | Beans de Kafka, Jackson e MinIO |

## 3. Componentes principais

- **`PedidoPagoSubscribe#listen`**: desserializa o JSON, converte com `PedidoMapper#map` e chama o gerador. Captura toda `Exception`.
- **`GeradorNotaFiscalService#gerar`**: gera o PDF, envia ao bucket como `notafiscal_pedido_<codigo>.pdf`, obtém a URL e publica. Captura toda `Exception`.
- **`NotaFiscalService#gerarNota`**: compila `reports/nota-fiscal.jrxml` a cada chamada, preenche com os dados do pedido e exporta para PDF.
- **`BucketService`**: `upload` e `getUrl` (URL pré-assinada de `GET`, válida por 1 hora). Converte exceções em `RuntimeException`.
- **`FaturamentoPublisher#publicar`**: monta `AtualizacaoStatusPedidoDTO` com status `FATURADO` e envia ao tópico. Captura toda `Exception`.

### Conteúdo do PDF (`faturamento/src/main/resources/reports/nota-fiscal.jrxml`)

| Área | Conteúdo |
|---|---|
| Topo | logotipo (`reports/logo.png`) e título "Nota Fiscal" |
| Cabeçalho | nome, CPF, logradouro, número, bairro, e-mail, telefone, data e total do pedido |
| Itens | código (`codigoProduto`), nome, quantidade, valor unitário, total do item |
| Rodapé da tabela | total do pedido (o mesmo valor recebido; não é somado a partir dos itens) |
| Rodapé da página | "Gerada em:" com a data do momento da geração |

O serviço não atribui número, série ou chave à nota. O arquivo é identificado só pelo código do pedido.

Observado nos PDFs gerados em execução: o rótulo "Logradouro:" aparece cortado ("Logradour"); campos ausentes são impressos como `null`; com `itens` vazio o PDF sai em branco, sem cabeçalho. O formato de moeda e o idioma da data não são fixados no projeto (inferido: dependem do locale da JVM; o teste mostrou `R$35.5` e `January 1, 2027`).

O arquivo `reports/nota-fiscal.jasper` está versionado, mas o código usa apenas o `.jrxml`.

## 4. Fluxo de execução

1. `PedidoPagoSubscribe` recebe a mensagem de `icompras.pedidos-pagos`.
2. `PedidoMapper` monta `Pedido`, `Cliente` e `ItemPedido`.
3. `NotaFiscalService` gera o PDF em memória.
4. `BucketService#upload` grava o objeto; `BucketService#getUrl` gera a URL.
5. `FaturamentoPublisher` publica o pedido faturado em `icompras.pedidos-faturados`.

Não há validação dos campos recebidos em nenhum desses passos. O tratamento de falhas está em [integrations.md](integrations.md#6-tratamento-de-falhas).

## 5. Dependências

Java 21 e Spring Boot 3.5.0 (`faturamento/pom.xml`):

- `spring-boot-starter-web` e `spring-kafka`
- `io.minio:minio` 8.5.17
- JasperReports 7.0.6 (`jasperreports`, `jasperreports-pdf`)
- Lombok
- Testes: `spring-boot-starter-test`, `spring-kafka-test`

Não há dependência de persistência, segurança, Feign ou Actuator.

## 6. Configurações

`faturamento/src/main/resources/application.yml`:

| Propriedade | Valor |
|---|---|
| `server.port` | `8083` |
| `spring.kafka.bootstrap-servers` | `http://localhost:29092` |
| `spring.kafka.consumer.group-id` | `icompras-faturamento` (sem efeito, ver abaixo) |
| `spring.kafka.consumer.auto-offset-reset` | `earliest` |
| `icompras.config.kafka.topics.pedidos-pagos` | `icompras.pedidos-pagos` |
| `icompras.config.kafka.topics.pedidos-faturados` | `icompras.pedidos-faturados` |
| `minio.url` | `http://localhost:9000` |
| `minio.access-key` / `secret-key` | fixos no arquivo (valores de desenvolvimento local) |
| `minio.bucket-name` | `icompras.faturas` |

- O consumidor usa o grupo `i-compras-faturamento`, definido em `@KafkaListener(groupId = ...)`, que prevalece sobre a propriedade (verificado em execução).
- `spring.application` está escrito como `name=faturamento` (com `=`), então `spring.application.name` não é definido (inferido; o nome não aparece nos logs).
- `KafkaConfig#consumerFactory` e `KafkaConfig#kafkaListener` não são usados pelo listener, que usa a fábrica autoconfigurada pelo Spring Boot. A fábrica declarada não define servidor nem desserializadores; em execução, o consumidor usou `StringDeserializer` e o servidor da propriedade. `producerFactory` e `kafkaTemplate` são os usados na publicação (inferido).
- `KafkaConfig#objectMapper` declara o `ObjectMapper` do serviço: omite campos `null` e ignora propriedades desconhecidas.

Não há perfis Spring nem configurações por ambiente no serviço.

## 7. Observações técnicas

- **O JAR empacotado não gera notas** (verificado com `java -jar`): `NotaFiscalService` usa `logo.getFile()`, que lança `FileNotFoundException` para recurso dentro do JAR. Com `./mvnw spring-boot:run` a geração funciona.
- O serviço não cria o bucket; sem ele o envio falha com "The specified bucket does not exist" (verificado em execução).
- Os logs incluem o JSON recebido e o `toString` do pedido (nome, CPF, endereço, e-mail, telefone) e o JSON publicado com a URL pré-assinada.
- Não há autenticação nem autorização nas rotas HTTP.
- Cada PDF com o logotipo teve cerca de 4,6 MB nos testes.
- Único teste existente: `FaturamentoApplicationTests#contextLoads`.
