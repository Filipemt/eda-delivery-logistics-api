# Integrações — clientes

## 1. Visão geral

O serviço só é consumido. Não faz chamadas HTTP, não publica nem consome mensagens. Sua única dependência externa é o PostgreSQL.

## 2. Comunicação síncrona

Consumidor identificado no repositório: `pedidos`, via OpenFeign.

- Interface: `pedidos/src/main/java/com/filipecode/icompras/pedidos/infrastructure/feign/ClientesClient.java` (`obterDados`).
- URL: `icompras.pedidos.clients.clientes.url` = `http://localhost:8082/clientes` (`pedidos/src/main/resources/application.yml`).
- Rota usada: `GET /clientes/{codigo}`.

## 3. Comunicação assíncrona

Não há tópicos, filas, produtores ou consumidores neste serviço.

## 4. Dependências entre microserviços

| Quem chama (`pedidos`) | Para quê |
|---|---|
| `PedidoValidator#validarCliente` | confirmar que o cliente existe ao criar o pedido |
| `PedidoService#carregarDadosCliente`, via `prepararPublicarPedidoPago` | completar os dados após pagamento confirmado |
| `PedidoService#carregarDadosCliente`, via `carregarDadosCompletosPedido` | completar a consulta de um pedido |

Os dados obtidos seguem no evento de pedido pago (`pedidos/.../infrastructure/representation/DetalhePedidoMapper.java`). `faturamento` os recebe e usa no PDF da nota (`faturamento/.../infrastructure/kafka/PedidoKafkaMapper.java`, `faturamento/.../infrastructure/jasper/JasperGeradorPdfNotaFiscal.java`), sem chamar `clientes`.

Os detalhes desses fluxos serão documentados junto de `pedidos` e `faturamento`.

## 5. Contratos de comunicação

Resposta de `GET /clientes/{codigo}`: ver [api.md](api.md). O `pedidos` mantém cópia própria do contrato em `infrastructure/feign/dto/ClienteDTO.java`, com os mesmos oito campos. Não há contrato compartilhado nem versionamento.

## 6. Tratamento de falhas

O serviço `clientes` não tem timeout, retry ou circuit breaker, pois não faz chamadas.

No `pedidos`, conforme o código (não executado nesta documentação):

- em `PedidoValidator`, `404` vira `ValidationException` no campo `codigoCliente`; outros erros do Feign não são capturados;
- em `PedidoService#carregarDadosCliente` não há captura de erro, inclusive para `404`.
