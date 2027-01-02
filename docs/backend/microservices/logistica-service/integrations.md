# Integrações — logistica

> `…/` abrevia `logistica/src/main/java/com/filipecode/icompras/logistica/`.

## 1. Visão geral

A única integração é o Kafka: o serviço consome o evento de pedido faturado e publica o evento de pedido enviado.

## 2. Comunicação síncrona

Não há. O serviço não faz chamadas HTTP, e não há no repositório quem o chame por HTTP.

## 3. Comunicação assíncrona

| Direção | Tópico | Grupo | Classe |
|---|---|---|---|
| consome | `icompras.pedidos-faturados` | `icompras-logistica` | `…/infrastructure/messaging/FaturamentoSubscriber.java` (`listen`) |
| publica | `icompras.pedidos-enviados` | — | `…/infrastructure/messaging/EnvioPedidoKafkaPublisher.java` (`publicar`) |

Com `auto-offset-reset: earliest`, um grupo sem offset gravado lê o tópico desde o início. O listener não configura concorrência. Nenhum dos serviços declara os tópicos (partições, retenção) no código.

## 4. Dependências entre microserviços

| Serviço | Relação |
|---|---|
| `faturamento` | produz o evento consumido (`faturamento/.../publisher/FaturamentoPublisher.java`, `publicar`) |
| `pedidos` | consome o evento publicado e atualiza o pedido (`pedidos/.../subscriber/AtualizacaoStatusPedidoSubscribe.java`, `receberAtualizacao`) |

Em `pedidos`, `AtualizacaoStatusPedidoService#atualizarStatus` grava o status recebido e, se não forem `null`, a URL da nota e o código de rastreio. Não confere o status anterior; pedido não encontrado é ignorado. O mesmo listener de `pedidos` consome também `pedidos-faturados`, em paralelo a este serviço.

O que está descrito sobre os outros serviços vem da leitura do código; eles não foram executados.

## 5. Contratos de comunicação

Mensagens JSON enviadas como `String`. Não há contrato compartilhado, schema nem versão: cada serviço mantém o seu record.

### Entrada — `AtualizacaoFaturamentoDTO`

O que o `faturamento` publica (sem chave), segundo `AtualizacaoStatusPedidoDTO`:

```json
{ "codigo": 101, "statusPedido": "FATURADO", "urlNotaFiscal": "http://..." }
```

| Campo | Tipo | Uso em `logistica` |
|---|---|---|
| `codigo` | `Long` | copiado para a saída |
| `statusPedido` | `FATURADO` ou `ENVIADO` | desserializado, não conferido |
| `urlNotaFiscal` | `String` | desserializado, não usado |
| `codigoRastreio` | `String` | ignorado |

Nenhum campo é obrigatório. Propriedades desconhecidas são ignoradas.

### Saída — `AtualizacaoEnvioPedido`

- Chave: texto fixo `Dados pedido enviado`, igual para todos os pedidos. Como consequência (inferida do particionamento padrão do Kafka), todas as mensagens vão para a mesma partição.
- Sem cabeçalhos.
- Valor:

```json
{ "codigo": 101, "statusPedido": "ENVIADO", "codigoRastreio": "BRRV987317277" }
```

Campos `null` são omitidos. A URL da nota não é repassada.

## 6. Tratamento de falhas

Não há configuração de retry, dead letter topic, error handler, timeout próprio, idempotência de consumo ou transação Kafka. Como o listener e o publisher capturam as exceções, uma mensagem com erro não é reentregue: o offset avança.

### Entrada (executado)

| Mensagem | Resultado |
|---|---|
| válida, no formato do `faturamento` | publica `ENVIADO` com código de rastreio |
| texto que não é JSON | log `ERROR` (`StreamReadException`), nada publicado |
| `codigo` não numérico (`"abc"`) | log `ERROR` (`InvalidFormatException`), nada publicado |
| `statusPedido` fora do enum (`PAGO`) | log `ERROR` (`InvalidFormatException`), nada publicado |
| `null` (literal JSON) | log `ERROR` (`NullPointerException`), nada publicado |
| `{}` | **publica** `{"statusPedido":"ENVIADO","codigoRastreio":"..."}`, sem `codigo` |
| só `codigo`, ou sem `urlNotaFiscal` | publica normalmente |
| `statusPedido` igual a `ENVIADO` | publica normalmente, com um código novo |
| campo desconhecido | ignorado, publica normalmente |
| mesma mensagem duas vezes | publica duas vezes, com códigos diferentes |
| offset recuado (reentrega) | publica de novo, com códigos novos |

Como o `pedidos` sobrescreve o código de rastreio quando ele vem preenchido, numa duplicidade fica gravado o último consumido (inferido da leitura).

### Publicação

- Testado com tópico de saída de nome inválido: `send` lançou `KafkaException`, o publisher registrou "Erro ao publicar envio do pedido" em nível **`INFO`** (o `ERROR` veio do log do próprio Spring Kafka e do cliente Kafka), o subscriber registrou "processado com sucesso" e o offset avançou. O evento de envio foi perdido.
- `send` é assíncrono e o retorno não é tratado. Em falhas que só ocorrem depois do retorno, "Pedido publicado com sucesso" já terá sido registrado (inferido da leitura, não executado).
- Reenvios do produtor seguem os padrões do cliente Kafka (`delivery.timeout.ms` de 120 s, `max.block.ms` de 60 s, observados em execução).

### Ordem dos eventos em `pedidos` (inferido, não executado)

`pedidos` recebe `FATURADO` e `ENVIADO` por tópicos diferentes, e o Kafka não garante ordem entre eles. Se `ENVIADO` for processado antes, o `FATURADO` posterior volta o status do pedido para `FATURADO`.
