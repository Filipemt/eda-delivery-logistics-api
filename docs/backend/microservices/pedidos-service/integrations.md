# Integrações — pedidos

> `…/` abrevia `pedidos/src/main/java/com/filipecode/icompras/pedidos/`.

## 1. Visão geral

Chama `clientes` e `produtos` por HTTP, publica o pedido pago no Kafka e consome o faturamento e o envio. O serviço bancário é um stub interno.

## 2. Comunicação síncrona

| Client | Rota | URL configurada em | Usado em |
|---|---|---|---|
| `ClientesClient#obterDados` (Feign) | `GET /clientes/{codigo}` | `icompras.pedidos.clients.clientes.url` | `PedidoValidator#validarCliente`, `PedidoService#carregarDadosCliente` (porta `ClientesGateway`) |
| `ProdutosClient#obterDados` (Feign) | `GET /produtos/{codigo}` | `icompras.pedidos.clients.produtos.url` | `PedidoValidator#validarItem`, `PedidoService#carregarDadosProduto` (porta `ProdutosGateway`) |
| `ServicoBancarioClient#solicitarPagamento` | não há chamada externa | — | `PedidoService#criarPedido`, `#adicionarNovoPagamento` (porta `PagamentoGateway`) |

O retorno do pagamento é recebido em `POST /pedidos/callback-pagamentos` (ver [api.md](api.md)). Nenhum serviço deste repositório chama essa rota; o chamador real não está identificado.

## 3. Comunicação assíncrona

| Tópico | Papel de `pedidos` | Chave | Outro lado |
|---|---|---|---|
| `icompras.pedidos-pagos` | produz (`PagamentoPublisher#publicar`) | `"dados"` (fixa) | `faturamento` consome |
| `icompras.pedidos-faturados` | consome (`AtualizacaoStatusPedidoSubscribe`) | — | `faturamento` produz |
| `icompras.pedidos-enviados` | consome (mesmo listener) | — | `logistica` produz |

Grupo consumidor: `icompras-atualizacao-pedido`, com `auto-offset-reset: earliest`. Não há declaração de tópicos no código (`NewTopic`); a criação depende do broker ou é manual.

## 4. Dependências entre microserviços

| Serviço | Dependência | Para quê |
|---|---|---|
| `clientes` | síncrona | validar o cliente na criação e obter os dados dele na consulta e no pagamento aprovado |
| `produtos` | síncrona | validar os produtos na criação e obter o nome na consulta e no pagamento aprovado |
| `faturamento` | assíncrona | recebe o pedido pago; devolve status e URL da nota |
| `logistica` | assíncrona (indireta) | reage ao faturamento; devolve status e código de rastreio |

## 5. Contratos de comunicação

Cada serviço mantém sua própria cópia; não há contrato compartilhado nem versionamento.

### Respostas consumidas

- `ClienteDTO`: `codigo`, `nome`, `cpf`, `logradouro`, `numero`, `bairro`, `email`, `telefone`.
- `ProdutoDTO`: `codigo`, `nome`, `valorUnitario` (este último não é usado).

### Publicado em `pedidos-pagos` (`DetalhePedidoDTO`)

```json
{"codigo":1,"codigoCliente":1,"nome":"João da Silva","cpf":"52998224725","logradouro":"Rua das Flores","numero":"101","bairro":"Centro","email":"joao.silva@email.com","telefone":"82999990001","dataPedido":"2027-01-01","total":25.50,"status":"PAGO","itens":[{"codigoProduto":1,"nome":"Smartphone Galaxy A54","quantidade":2,"valorUnitario":10.00,"total":20.00}]}
```

`total` do item vem de `ItemPedido#getTotal`. Campos nulos são omitidos. A chave de pagamento não é enviada.

### Consumido (`AtualizacaoStatusPedidoDTO`)

| Campo | `pedidos-faturados` (de `faturamento`) | `pedidos-enviados` (de `logistica`) |
|---|---|---|
| `codigo` | sim | sim |
| `statusPedido` | `FATURADO` | `ENVIADO` |
| `urlNotaFiscal` | sim | não |
| `codigoRastreio` | não | sim |

Como `pedidos` aplica (`Pedido#atualizarStatus`):

- `statusPedido` é sempre gravado, sem conferir o estado atual; **se vier ausente, o status vira nulo**;
- `urlNotaFiscal` e `codigoRastreio` só são gravados se não forem nulos;
- campos desconhecidos são ignorados.

## 6. Tratamento de falhas

**HTTP.** Não há timeout, retry, circuit breaker ou fallback configurado; valem os padrões do OpenFeign (*não verificados em execução*). Os adapters Feign convertem só o `404` (`ClienteNaoEncontradoException`, `ProdutoNaoEncontradoException`), tratado apenas em `PedidoValidator`. Os demais erros, e o `404` em `PedidoService`, resultam em `500`.

**Publicação.** `kafkaTemplate.send` é assíncrono e o resultado não é verificado; `PagamentoPublisher` captura as exceções e só registra log. Com o broker inacessível, o callback ficou bloqueado cerca de 60 s, respondeu `200` e o pedido ficou `PAGO`, sem evento e sem reenvio. O log de erro do produtor incluiu o conteúdo da mensagem, com dados do cliente. Não há outbox.

**Consumo.** `AtualizacaoStatusPedidoSubscribe#receberAtualizacao` captura qualquer exceção: a mensagem não é reprocessada e não há DLQ. O log traz a mensagem recebida, mas não a causa do erro. Status fora do enum e JSON inválido são descartados assim. Pedido inexistente é ignorado, e o log diz "atualizado com sucesso".
