# Arquitetura — faturamento

> Referências relativas à raiz do repositório. `…/` abrevia `faturamento/src/main/java/com/filipecode/icompras/faturamento/`.
> "Verificado em execução" indica comportamento observado rodando o serviço; "inferido" indica leitura do código ou do framework, sem execução.

## 1. Visão geral

Consome o evento de pedido pago, gera o PDF da nota fiscal, grava o arquivo no MinIO e publica o evento de pedido faturado com a URL do arquivo. Também expõe duas rotas HTTP de acesso direto ao bucket. Escuta na porta `8083`. Não tem banco de dados e não faz chamadas HTTP a outros microserviços.

Referências: `…/infrastructure/kafka/PedidoPagoSubscribe.java`, `…/application/FaturamentoService.java`, `…/infrastructure/web/BucketController.java`, `faturamento/src/main/resources/application.yml`.

## 2. Estrutura de pacotes

Arquitetura hexagonal ([ADR 0004](../../../adr/0004-arquitetura-hexagonal-em-faturamento.md)).

| Pacote | Conteúdo | Responsabilidade |
|---|---|---|
| (raiz) | `FaturamentoApplication` | Inicialização Spring Boot |
| `domain` | `Pedido`, `Cliente`, `ItemPedido`, `StatusPedido` | Dados da nota e nome do arquivo; sem Spring, Jackson, MinIO ou Jasper; não são persistidos |
| `application` | `FaturamentoService`, `ArquivoService`, `Arquivo` | Casos de uso e o arquivo que trafega entre as portas |
| `application.port.in` | `FaturamentoUseCase`, `ArquivoUseCase` | Portas de entrada |
| `application.port.out` | `GeradorPdfNotaFiscal`, `ArmazenamentoArquivos`, `PublicadorPedidoFaturado` | Portas de saída |
| `infrastructure.kafka` | `PedidoPagoSubscribe`, `PedidoKafkaMapper`, `KafkaPublicadorPedidoFaturado` | Consumo e publicação |
| `infrastructure.kafka.dto` | `DetalhePedidoDTO`, `DetalheItemPedidoDTO`, `AtualizacaoStatusPedidoDTO` | Formato dos eventos |
| `infrastructure.web` | `BucketController` | Rotas `/bucket` |
| `infrastructure.jasper` | `JasperGeradorPdfNotaFiscal` | Geração do PDF |
| `infrastructure.minio` | `MinioArmazenamentoArquivos` | Envio de arquivos e geração de URL |
| `infrastructure.config` | `KafkaConfig`, `BucketConfig`, `MinioProps`, `XmlConverterConfig`, `CompatibilidadeHttpConfig`, `CorsSemConfiguracaoProcessor` | Beans de Kafka, Jackson, MinIO e respostas HTTP mantidas como no Boot 3.5 |

## 3. Componentes principais

- **`PedidoPagoSubscribe#listen`**: desserializa o JSON, converte com `PedidoKafkaMapper#map` e chama `FaturamentoUseCase#faturar`. Captura toda `Exception`.
- **`FaturamentoService#faturar`**: gera o PDF, envia ao bucket com o nome de `Pedido#nomeArquivoNotaFiscal` (`notafiscal_pedido_<codigo>.pdf`), obtém a URL e publica. Captura toda `Exception`.
- **`JasperGeradorPdfNotaFiscal#gerar`**: compila `reports/nota-fiscal.jrxml` a cada chamada, preenche com os dados do pedido e exporta para PDF. O relatório lê os itens pelos getters de `ItemPedido` (`codigo`, `nome`, `quantidade`, `valorUnitario`, `total`).
- **`MinioArmazenamentoArquivos`**: `enviar` e `obterUrl` (URL pré-assinada de `GET`, válida por 1 hora). Converte exceções em `RuntimeException`.
- **`ArquivoService`**: repassa as operações das rotas `/bucket` ao armazenamento.
- **`KafkaPublicadorPedidoFaturado#publicar`**: monta `AtualizacaoStatusPedidoDTO` com status `FATURADO` e envia ao tópico. Captura toda `Exception`.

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
2. `PedidoKafkaMapper` monta `Pedido`, `Cliente` e `ItemPedido`.
3. `JasperGeradorPdfNotaFiscal` gera o PDF em memória.
4. `MinioArmazenamentoArquivos#enviar` grava o objeto; `#obterUrl` gera a URL.
5. `KafkaPublicadorPedidoFaturado` publica o pedido faturado em `icompras.pedidos-faturados`.

Não há validação dos campos recebidos em nenhum desses passos. O tratamento de falhas está em [integrations.md](integrations.md#6-tratamento-de-falhas).

## 5. Dependências

Java 21 e Spring Boot 4.1.4 (`faturamento/pom.xml`):

- `spring-boot-starter-webmvc` e `spring-boot-starter-kafka`
- `jackson-datatype-jdk8` e `jackson-datatype-jsr310` (Jackson 2, usado pelo `ObjectMapper` do serviço; o Spring MVC usa Jackson 3)
- `io.minio:minio` 8.5.17
- JasperReports 7.0.6 (`jasperreports`, `jasperreports-pdf`)
- Lombok
- Testes: `spring-boot-starter-test`

Não há dependência de persistência, segurança, Feign ou Actuator.

## 6. Configurações

`faturamento/src/main/resources/application.yml`:

| Propriedade | Valor |
|---|---|
| `server.port` | `8083` |
| `server.tomcat.max-parameter-count` | `10000` |
| `server.tomcat.max-part-count` | `-1` (sem limite) |
| `server.tomcat.max-part-header-size` | `10KB` |
| `spring.jackson.datatype.datetime.write-dates-as-timestamps` | `true` (mantém o `timestamp` numérico nos erros em JSON) |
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
- `KafkaConfig#objectMapper` declara o `ObjectMapper` (Jackson 2) usado no consumo e na publicação: omite campos `null` e ignora propriedades desconhecidas.
- `XmlConverterConfig` mantém o `timestamp` em ISO-8601 nos erros em XML. Usa o suporte a Jackson 2 do Spring, marcado para remoção.
- CORS não é configurado. `CorsSemConfiguracaoProcessor` recusa o preflight com `403` e envia os headers `Vary`, como no Spring 6.2.
- `CompatibilidadeHttpConfig` mantém o `405` do `TRACE` sem corpo.

Não há perfis Spring nem configurações por ambiente no serviço.

## 7. Observações técnicas

- **O JAR empacotado não gera notas** (verificado com `java -jar`): `JasperGeradorPdfNotaFiscal` usa `logo.getFile()`, que lança `FileNotFoundException` para recurso dentro do JAR. Com `./mvnw spring-boot:run` a geração funciona.
- O serviço não cria o bucket; sem ele o envio falha com "The specified bucket does not exist" (verificado em execução).
- Os logs incluem o JSON recebido e o `toString` do pedido (nome, CPF, endereço, e-mail, telefone) e o JSON publicado com a URL pré-assinada.
- Não há autenticação nem autorização nas rotas HTTP.
- Cada PDF com o logotipo teve cerca de 4,6 MB nos testes.
- Há apenas testes unitários de domínio (`PedidoTest`, `ItemPedidoTest`).
