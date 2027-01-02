# ADR 0004 — Arquitetura hexagonal e DDD pragmático em faturamento

- **Status:** aceito
- **Data:** 2027-01-01
- **Escopo:** microserviço `faturamento`

## Contexto

Consumo Kafka, geração do PDF, armazenamento e publicação dependiam diretamente uns dos outros e das bibliotecas (Jasper, MinIO). A expectativa é que o produto cresça.

## Decisão

- Três camadas: `domain`, `application` e `infrastructure` (`kafka`, `web`, `jasper`, `minio` e `config`).
- O domínio não depende de Spring, Jackson, MinIO ou Jasper. `ItemPedido` continua um bean com getters, porque o relatório o lê por reflexão.
- Portas de entrada `FaturamentoUseCase` e `ArquivoUseCase`; portas de saída `GeradorPdfNotaFiscal`, `ArmazenamentoArquivos` e `PublicadorPedidoFaturado`.
- O domínio não ganha validações: o serviço continua faturando eventos incompletos, como registrado em [MODEL.md](../domain/pedidos/MODEL.md#9-pontos-de-atenção).
- Spring Boot 4.1.4. O consumo e a publicação continuam com o `ObjectMapper` de Jackson 2; as respostas HTTP passam a usar Jackson 3, com configuração para manter o formato dos erros.
- Tópicos, grupo consumidor, JSON, nome e conteúdo do PDF e rotas `/bucket` não mudam. O defeito do JAR com `logo.png` também permanece.
- Os testes anteriores foram removidos; por ora há apenas testes unitários de domínio.

## Consequências

- O domínio é testável sem Spring, Kafka ou MinIO.
- Há mais classes e um mapper entre o evento e o domínio.
- Diferenças que vieram com o Spring Boot 4.1 e permanecem: `OPTIONS` com `Accept: text/html` em caminho inexistente não traz mais o header `Allow`; requisições acima dos limites, já recusadas antes, respondem `413` (antes `500`) ou `414` (antes `400`).
- O preflight sem CORS e o `TRACE` continuam como no Boot 3.5, por `CorsSemConfiguracaoProcessor` e `CompatibilidadeHttpConfig`, que precisam ser revistos se o CORS for configurado ou o framework atualizado.
- `XmlConverterConfig` depende de classes do Spring marcadas para remoção.
- Controller, casos de uso, adaptadores e subida do contexto ficam sem teste automatizado.
