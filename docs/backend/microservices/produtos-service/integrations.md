# Integrações — produtos

## 1. Visão geral

O serviço só é consumido. Não faz chamadas HTTP, não publica nem consome mensagens. Sua única dependência externa é o PostgreSQL.

## 2. Comunicação síncrona

Consumidor identificado no repositório: `pedidos`, via OpenFeign.

- Interface: `pedidos/src/main/java/com/filipecode/icompras/pedidos/infrastructure/feign/ProdutosClient.java` (`obterDados`).
- URL: `icompras.pedidos.clients.produtos.url` = `http://localhost:8081/produtos` (`pedidos/src/main/resources/application.yml`).
- Rota usada: `GET /produtos/{codigo}`.

## 3. Comunicação assíncrona

Não há tópicos, filas, produtores ou consumidores neste serviço.

## 4. Dependências entre microserviços

| Quem chama (`pedidos`) | Para quê |
|---|---|
| `PedidoValidator#validarItem` | confirmar que cada produto existe ao criar o pedido |
| `PedidoService#carregarDadosProduto`, via `prepararPublicarPedidoPago` | obter o nome após pagamento confirmado |
| `PedidoService#carregarDadosProduto`, via `carregarDadosCompletosPedido` | obter o nome ao consultar um pedido |

Dos dados retornados, `pedidos` aproveita apenas a existência e o `nome`. O `valorUnitario` do item e o total do pedido vêm do corpo da requisição do pedido, não deste serviço (`pedidos/.../domain/Pedido.java#criar`). *Lido no código; `pedidos` não foi executado.*

O nome segue no evento de pedido pago (`pedidos/.../infrastructure/representation/DetalhePedidoMapper.java`, `DetalheItemPedidoDTO`). `faturamento` o recebe (`faturamento/.../infrastructure/kafka/PedidoKafkaMapper.java`) e há o campo `nome` no relatório `faturamento/src/main/resources/reports/nota-fiscal.jrxml`, sem chamada a `produtos`.

Os detalhes desses fluxos cabem à documentação de `pedidos` e `faturamento`.

## 5. Contratos de comunicação

Resposta de `GET /produtos/{codigo}`: ver [api.md](api.md). O `pedidos` mantém cópia própria do contrato em `infrastructure/feign/dto/ProdutoDTO.java`, com os mesmos três campos. Não há contrato compartilhado nem versionamento.

## 6. Tratamento de falhas

O serviço `produtos` não tem timeout, retry ou circuit breaker, pois não faz chamadas.

No `pedidos`, conforme o código (não executado nesta documentação):

- em `PedidoValidator#validarItem`, `404` vira `ValidationException` no campo `codigoProduto`; outros erros do Feign não são capturados;
- em `PedidoService#carregarDadosProduto` não há captura de erro, inclusive para `404`.
