# Glossário — Pedidos

## Visão geral

Acompanha a compra de um cliente desde o registro até o envio: pagamento, nota fiscal e rastreio. Envolve os microserviços `pedidos`, `faturamento` e `logistica`, e consulta `clientes` e `produtos`.

## Termos

| Termo | Definição | Observações |
|---|---|---|
| Pedido | Compra de um cliente, com itens, total e status | Agregado `Pedido`, tabela `pedidos` |
| Item do pedido | Produto, quantidade e valor unitário dentro de um pedido | `ItemPedido`, tabela `item_pedido` |
| Código | Identificador numérico do pedido, gerado pelo banco | Liga os eventos entre os serviços |
| Total | Valor absoluto da soma de valor unitário × quantidade | Calculado na criação (`Pedido#criar`) |
| Valor unitário | Preço do item informado por quem cria o pedido | Não vem do cadastro de produtos |
| Status | Estado atual do pedido | `StatusPedido` |
| Observações | Texto livre sobre o pagamento | Gravado na recusa e no novo pagamento |
| Dados de pagamento | Texto (`dados`/`dadosCartao`) e tipo | Não são gravados nem usados |
| Tipo de pagamento | `DEBIT`, `CREDIT` ou `PIX` | `TipoPagamento` |
| Chave de pagamento | `UUID` que identifica a solicitação de pagamento | Gerada por um stub; conferida no callback |
| Serviço bancário | Quem processaria o pagamento | Não existe: `ServicoBancarioClient` é um stub (porta `PagamentoGateway`) |
| Callback de pagamento | Chamada que informa aprovação ou recusa | `POST /pedidos/callback-pagamentos` |
| Novo pagamento | Nova solicitação para um pedido existente | `POST /pedidos/pagamentos` |
| Pedido pago | Evento com o pedido completo, publicado após a aprovação | Tópico `pedidos-pagos` |
| Faturamento | Geração do PDF da nota e publicação da sua URL | Serviço `faturamento`, sem banco |
| Nota fiscal | PDF `notafiscal_pedido_{codigo}.pdf` guardado no MinIO | O código não mostra emissão fiscal oficial |
| URL da nota fiscal | Link temporário para o PDF | Expira em 1 hora; `urlNotaFiscal` / `url_nf` |
| Envio | Etapa que atribui o código de rastreio | Serviço `logistica`, sem banco |
| Código de rastreio | `BR` + 2 letras + 9 dígitos, aleatório | `EnvioPedidoService#gerarCodigoRastreio` |

## Relacionamentos entre conceitos

- Um pedido pertence a um cliente, referenciado pelo código.
- Um pedido tem itens (a API aceita zero); cada item referencia um produto pelo código.
- Um pedido guarda uma só chave de pagamento, uma URL de nota e um código de rastreio; não há histórico.

## Observações

- "Pedido" em `faturamento` (`model/Pedido.java`) é outro formato: traz o cliente dentro e não tem status.
- Em `faturamento`, o `codigo` do item (`model/ItemPedido.java`) é o código do produto.
- `StatusPedido` existe em três versões: seis valores em `pedidos`, `FATURADO` em `faturamento`, `FATURADO` e `ENVIADO` em `logistica`.
- O atributo de status chama-se `status` na entidade e no evento de pedido pago, e `statusPedido` nos eventos de faturamento e envio.
- `total` significa o total do pedido ou o do item (`valorUnitario × quantidade`); o do item não é gravado.
- `PREPARANDO_ENVIO` está no enum e no banco, mas nenhum serviço o produz.
- `ServicoBancarioClient`, `ClientesClient` e `ProdutosClient` são classes de acesso, não o conceito de cliente.
