# Integrações — faturamento

## 1. Visão geral

Consome `icompras.pedidos-pagos`, grava o PDF no MinIO e publica em `icompras.pedidos-faturados`. Dependências externas: Kafka e MinIO.

## 2. Comunicação síncrona

Não há chamadas HTTP a outros microserviços, e nenhum deles chama este serviço.

**MinIO** (SDK `io.minio`, cliente criado em `BucketConfig#bucketClient`):

| Operação | Método | Uso |
|---|---|---|
| `putObject` | `BucketService#upload` | gravar a nota (e arquivos do `POST /bucket`) |
| `getPresignedObjectUrl` | `BucketService#getUrl` | URL de `GET` válida por 1 hora |

## 3. Comunicação assíncrona

| Direção | Tópico | Componente | Grupo | Chave |
|---|---|---|---|---|
| consome | `icompras.pedidos-pagos` | `PedidoPagoSubscribe#listen` | `i-compras-faturamento` | ignorada |
| publica | `icompras.pedidos-faturados` | `FaturamentoPublisher#publicar` | — | sem chave |

As mensagens são JSON em `String`. O serviço não declara os tópicos (partições, retenção).

## 4. Dependências entre microserviços

| Serviço | Relação | Referência |
|---|---|---|
| `pedidos` | produz o pedido pago | `pedidos/.../infrastructure/kafka/PagamentoPublisher#publicar` |
| `pedidos` | consome o pedido faturado e grava status e URL | `pedidos/.../infrastructure/kafka/AtualizacaoStatusPedidoSubscribe` |
| `logistica` | consome o pedido faturado e gera o rastreio | `logistica/.../infrastructure/messaging/FaturamentoSubscriber#listen` |

Os dados de cliente e produto chegam prontos no evento, montados pelo `pedidos` (`PedidoService#prepararPublicarPedidoPago`); este serviço não consulta `clientes` nem `produtos`. Conceitos do pedido: [MODEL.md](../../../domain/pedidos/MODEL.md).

## 5. Contratos de comunicação

Os contratos são cópias em cada serviço, sem biblioteca compartilhada nem versionamento.

### Entrada: pedido pago (`DetalhePedidoDTO`)

```json
{
  "codigo": 102, "codigoCliente": 1,
  "nome": "João da Silva", "cpf": "52998224725",
  "logradouro": "Rua das Flores", "numero": "101", "bairro": "Centro",
  "email": "joao@email.com", "telefone": "82999990001",
  "dataPedido": "2027-01-01",
  "total": 35.50,
  "itens": [
    { "codigoProduto": 10, "nome": "Caneta", "quantidade": 3, "valorUnitario": 5.50, "total": 16.50 }
  ]
}
```

- `dataPedido` é tratada como texto e impressa como recebida. O `pedidos` a formata como `yyyy-MM-dd` (`DetalhePedidoMapper`).
- `codigoCliente` é recebido e não é usado.
- O `pedidos` também envia `status`, `urlNotaFiscal` e `codigoRastreio`, que são ignorados. O `status` não é conferido: o serviço fatura qualquer mensagem do tópico.
- O `total` do item vem de `ItemPedido#getTotal` no `pedidos` e segue no componente `total` do record `infrastructure/representation/DetalheItemPedidoDTO`. Conferido no mapper gerado (`DetalhePedidoMapperImpl`), não com o `pedidos` rodando.
- Nenhum campo é obrigatório na leitura.

### Saída: pedido faturado (`AtualizacaoStatusPedidoDTO`)

```json
{ "codigo": 102, "statusPedido": "FATURADO", "urlNotaFiscal": "http://localhost:9000/icompras.faturas/notafiscal_pedido_102.pdf?X-Amz-..." }
```

- O enum `StatusPedido` deste serviço só tem `FATURADO`.
- Campos `null` são omitidos.
- `pedidos` e `logistica` leem o mesmo formato com um campo a mais, `codigoRastreio`, que aqui não é enviado.
- A URL expira em 1 hora, e é ela que o `pedidos` grava. Não há no `faturamento` renovação automática; uma nova URL pode ser pedida em `GET /bucket`.

## 6. Tratamento de falhas

Não há retry, dead-letter topic, circuit breaker, transação nem controle de duplicidade, e o projeto não configura timeouts. Como as exceções são capturadas dentro do listener, o offset avança e **a mensagem com falha não é reprocessada**. O `pedidos` não recebe nenhum aviso.

Verificado em execução:

| Situação | Resultado | Log |
|---|---|---|
| JSON inválido | descartada | `ERROR` "Erro na consumação...", sem a causa |
| `codigo` com tipo errado (`"abc"`) | descartada | idem |
| conteúdo `null` ou sem `itens` (`{}`) | descartada | idem |
| bucket inexistente ou MinIO inacessível | nada gravado nem publicado | `INFO` "Erro ao gerar nota fiscal...", com stack trace |
| execução pelo JAR (`logo.png`) | nada gravado nem publicado | idem |
| `itens: []` | PDF em branco, publica `FATURADO` | sucesso |
| campos do cliente, `data` ou `total` ausentes | PDF com `null`, publica `FATURADO` | sucesso |
| sem `codigo` | grava `notafiscal_pedido_null.pdf` e publica sem `codigo` | sucesso |
| `total` diferente da soma dos itens | impresso como recebido, publica `FATURADO` | sucesso |
| mesma mensagem duas vezes | sobrescreve o PDF e publica de novo | sucesso |

- `PedidoPagoSubscribe` chama `log.error` passando `e.getMessage()` sem marcador `{}`, por isso a causa não aparece no log.

Inferido da leitura, não executado:

- falha na publicação deixa o PDF no bucket sem evento;
- `FaturamentoPublisher` não observa o resultado de `kafkaTemplate.send`, e captura exceções; `GeradorNotaFiscalService` pode registrar "gerada com sucesso" mesmo que o evento não tenha chegado ao Kafka.
