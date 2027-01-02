# Modelo Atual — Pedidos

> `P/`, `F/` e `L/` abreviam `pedidos/`, `faturamento/` e `logistica/` + `src/main/java/com/filipecode/icompras/<serviço>/`.
>
> Cada serviço foi conferido em execução **isoladamente**, com as mensagens dos outros simuladas. O fluxo integrado, com os três juntos, não foi executado.

## 1. Visão geral

Registra a compra, confirma o pagamento, gera a nota fiscal e atribui o rastreio. `pedidos` é o dono do pedido e do seu status; `faturamento` e `logistica` reagem a eventos e não têm banco.

## 2. Principais conceitos

Pedido, item, pagamento (chave e callback), nota fiscal, código de rastreio e status. Definições no [glossário](GLOSSARY.md).

## 3. Entidades e relacionamentos

- `Pedido`: `codigo`, `codigoCliente`, `dataPedido`, `total`, `chavePagamento`, `observacoes`, `status`, `codigoRastreio`, `urlNotaFiscal`, `itens`.
- `ItemPedido`: `codigo`, `pedido`, `codigoProduto`, `quantidade`, `valorUnitario`.
- Relação: um pedido para muitos itens. Cliente e produto são referências por código a outros serviços.
- Não persistidos: `dadosCliente`, `dadosPagamento`, nome do produto.

## 4. Regras de negócio

| # | Regra | Quando | Comportamento | Implementação |
|---|---|---|---|---|
| 1 | Cliente precisa existir e estar ativo | criação | `400` | `P/validator/PedidoValidator#validarCliente` |
| 2 | Produtos precisam existir e estar ativos | criação | `400` | `PedidoValidator#validarItem` |
| 3 | Pedido nasce `REALIZADO`, com data atual | criação | definido no servidor | `P/controller/mappers/PedidoMapper#afterMapping` |
| 4 | Total calculado no servidor | criação | `abs(soma(valorUnitario × quantidade))`, com o preço enviado pelo chamador | `PedidoMapper#calcularTotal` |
| 5 | Pagamento solicitado na criação | criação | grava a chave | `P/service/PedidoService#criarPedido` |
| 6 | Callback identifica o pedido por código e chave | callback | sem correspondência, ignora e responde `200` | `PedidoService#atualizarStatusPagamento` |
| 7 | Aprovação publica o pedido pago | `status = true` | `PAGO` e evento | `PedidoService#prepararPublicarPedidoPago` |
| 8 | Recusa registra o motivo | `status` falso ou omitido | `ERRO_PAGAMENTO` e `observacoes` | `PedidoService#atualizarStatusPagamento` |
| 9 | Novo pagamento reabre o pedido | `POST /pedidos/pagamentos` | `REALIZADO` e nova chave, em qualquer estado | `PedidoService#adicionarNovoPagamento` |
| 10 | Pedido pago gera nota | evento de pago | PDF no MinIO e evento `FATURADO` | `F/service/GeradorNotaFiscalService#gerar` |
| 11 | Nota usa os dados do evento | geração do PDF | não consulta outros serviços | `F/mapper/PedidoMapper#map`, `F/service/NotaFiscalService#gerarNota` |
| 12 | Pedido faturado gera rastreio | evento de faturado | código aleatório e evento `ENVIADO` | `L/domain/EnvioPedido#enviar` |
| 13 | Status vindo por evento é aplicado direto | faturados e enviados | sem conferir o estado atual | `P/service/AtualizacaoStatusPedidoService#atualizarStatus` |

## 5. Fluxos de negócio

**Criação**
1. `pedidos` converte o corpo, calcula o total e valida cliente e produtos.
2. Grava pedido e itens como `REALIZADO`.
3. Obtém a chave de pagamento no stub e devolve o código do pedido.

**Pagamento**
1. Alguém chama o callback com código, chave e resultado. Nada no repositório faz essa chamada.
2. Aprovado: marca `PAGO`, busca cliente e produtos, publica em `pedidos-pagos` e grava.
3. Recusado: marca `ERRO_PAGAMENTO`.
4. Para tentar de novo, `POST /pedidos/pagamentos` gera outra chave e volta a `REALIZADO`.

**Nota fiscal** (`faturamento`)
1. `PedidoPagoSubscribe#listen` consome `pedidos-pagos`.
2. `NotaFiscalService#gerarNota` preenche `reports/nota-fiscal.jrxml` com cliente, data, total e itens.
3. `BucketService#upload` grava `notafiscal_pedido_{codigo}.pdf`; `#getUrl` gera URL assinada válida por 1 hora.
4. `FaturamentoPublisher#publicar` envia `{codigo, statusPedido: FATURADO, urlNotaFiscal}` a `pedidos-faturados`.
5. `pedidos` grava status e URL.

**Envio** (`logistica`)
1. `FaturamentoSubscriber#listen` consome `pedidos-faturados`.
2. `EnvioPedidoService#enviar` cria o `EnvioPedido`, que gera o código de rastreio.
3. `EnvioPedidoKafkaPublisher#publicar` publica `{codigo, statusPedido: ENVIADO, codigoRastreio}` em `pedidos-enviados`.
4. `pedidos` grava status e rastreio.

**Consulta**: `pedidos` lê o pedido e busca, na hora, os dados do cliente e os nomes dos produtos.

## 6. Estados e transições

Fluxo previsto:

```
REALIZADO ──aprovado──▶ PAGO ──nota──▶ FATURADO ──rastreio──▶ ENVIADO
    │  ▲
 recusado  novo pagamento
    ▼  │
ERRO_PAGAMENTO
```

Gatilhos de fato implementados; nenhum deles confere o estado de origem:

| Gatilho | Estado resultante |
|---|---|
| `POST /pedidos` | `REALIZADO` |
| callback com `status = true` | `PAGO` |
| callback com `status` falso ou omitido | `ERRO_PAGAMENTO` |
| `POST /pedidos/pagamentos` | `REALIZADO` |
| mensagem em `pedidos-faturados` ou `pedidos-enviados` | o `statusPedido` recebido (qualquer valor do enum, ou nulo se ausente) |
| nenhum | `PREPARANDO_ENVIO` (só alcançável por mensagem publicada com esse valor) |

## 7. Eventos e integrações

| Evento (tópico `icompras.*`) | Produtor | Consumidores (grupo) |
|---|---|---|
| `pedidos-pagos` | `pedidos` | `faturamento` (`i-compras-faturamento`, fixo no código) |
| `pedidos-faturados` | `faturamento` | `pedidos` (`icompras-atualizacao-pedido`), `logistica` (`icompras-logistica`) |
| `pedidos-enviados` | `logistica` | `pedidos` (`icompras-atualizacao-pedido`) |

Contratos e falhas: [integrations.md](../../backend/microservices/pedidos-service/integrations.md).

## 8. Persistência

Tabelas `pedidos` e `item_pedido` no database `icompraspedidos` (ver [persistence.md](../../backend/microservices/pedidos-service/persistence.md)). O PDF da nota fica no bucket `icompras.faturas` do MinIO (`faturamento/src/main/resources/application.yml`).

## 9. Pontos de atenção

Comportamentos atuais, sem juízo de qual deveria ser a regra.

### Conferidos em execução (`pedidos`)

1. **Preço definido por quem faz o pedido.** O valor do cadastro de produtos não é usado.
2. **Quantidade zero ou negativa, valor negativo e pedido sem itens são aceitos.** O `abs` torna positivo um total negativo.
3. **Sem controle de transição.** Um pedido `ENVIADO` aceitou recusa, nova aprovação e novo pagamento, mantendo nota e rastreio antigos.
4. **Callback repetido publica o evento de novo.**
5. **`apiKey` não é conferida**, nem quando vazia.
6. **Callback sem `status` é tratado como recusa.**
7. **Cliente ou produto excluído depois do pedido:** a consulta e o callback aprovado respondem `500`; o pedido fica no status anterior. Recusa e novo pagamento continuam funcionando.
8. **Publicação que falha deixa o pedido `PAGO` sem evento**, sem reenvio.
9. **Eventos fora de ordem regridem o status:** `ENVIADO` seguido de `FATURADO` resultou em `FATURADO`.
10. **Evento sem `statusPedido` apaga o status.**
11. **Aprovação não limpa `observacoes`** de uma recusa anterior.

### Conferidos em execução (`faturamento` e `logistica`, isolados)

1. **O status recebido não é conferido:** uma mensagem desserializada em `pedidos-pagos` gera nota, e uma em `pedidos-faturados` gera evento `ENVIADO`.
2. **Eventos incompletos seguem adiante:** sem `codigo`, o PDF sai como `notafiscal_pedido_null.pdf`; `{}` em `pedidos-faturados` publica `ENVIADO` sem `codigo`; `itens: []` gera nota em branco e publica `FATURADO`.
3. **Mensagem inválida só gera log**, sem nova tentativa nem fila de descarte.
4. **Reentrega ou duplicata** sobrescreve o PDF ou gera outro código de rastreio.
5. **O JAR empacotado de `faturamento` não gera a nota** (`FileNotFoundException` ao ler o logo); com `spring-boot:run` gera.
6. **O bucket não é criado pelo serviço;** precisa existir antes.

Detalhes em [faturamento](../../backend/microservices/faturamento-service/integrations.md) e [logistica](../../backend/microservices/logistica-service/integrations.md).

### Inferidos da leitura (não executados)

1. **Corrida entre faturados e enviados:** `pedidos` e `logistica` consomem `pedidos-faturados` em paralelo; nada garante que `FATURADO` seja aplicado antes de `ENVIADO`.
2. **Callback publica antes de gravar `PAGO`:** um retorno muito rápido de `faturamento` poderia ser sobrescrito.
3. **Falha ao gerar ou enviar a nota** é só registrada em log (`GeradorNotaFiscalService#gerar`, nível `INFO`); o pedido fica `PAGO`, sem reprocessamento. O mesmo vale para falhas nos consumidores e publicadores de `faturamento` e `logistica`.
4. **A URL da nota gravada no pedido deixa de funcionar após 1 hora** e não é renovada.
5. **Reprocessar um evento** gera outra nota (mesmo nome de arquivo) ou outro código de rastreio.
6. **Código de rastreio sem garantia de unicidade** e sem transportadora envolvida.
7. **Dados pessoais** do cliente vão no evento de pago e aparecem nos logs.

### Dúvidas em aberto

- Quem deve chamar o callback, e como obteria a chave de pagamento, que não é exposta?
- O preço informado pelo chamador é intencional?
- Novo pagamento deveria ser restrito a `ERRO_PAGAMENTO`? O código não restringe.
- Para que serve `PREPARANDO_ENVIO`?
- A validade de 1 hora da URL da nota é intencional?

## 10. Referências na implementação

- `P/controller/`, `P/controller/mappers/PedidoMapper.java`
- `P/service/PedidoService.java`, `AtualizacaoStatusPedidoService.java`
- `P/validator/PedidoValidator.java`, `P/model/`, `P/repository/`
- `P/publisher/PagamentoPublisher.java`, `P/subscriber/AtualizacaoStatusPedidoSubscribe.java`, `P/client/`
- `F/subscribe/PedidoPagoSubscribe.java`, `F/service/`, `F/publisher/FaturamentoPublisher.java`, `F/bucket/BucketService.java`
- `L/domain/EnvioPedido.java`, `L/application/EnvioPedidoService.java`, `L/infrastructure/messaging/`
- `icompras-servicos/database/schema.sql`
