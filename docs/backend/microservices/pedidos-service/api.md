# API — pedidos

## 1. Visão geral

API REST de pedidos. Base: `http://localhost:8080/pedidos`. JSON na entrada e na saída. Sem autenticação ou autorização.

Referências: `PedidoController`, `RecebimentoCallbackPagamentoController`, DTOs em `web/dto` e `GlobalExceptionHandler` (em `pedidos/src/main/java/com/filipecode/icompras/pedidos/infrastructure/web/`).

Não há Bean Validation: nenhum corpo de entrada tem validação de campo.

## 2. Endpoints

### `POST /pedidos` — criar

Entrada (`NovoPedidoDTO`):

```json
{
  "codigoCliente": 1,
  "dadosPagamento": { "dados": "4111...", "tipoPagamento": "CREDIT" },
  "itens": [ { "codigoProduto": 1, "quantidade": 2, "valorUnitario": 10.00 } ]
}
```

- `tipoPagamento`: `DEBIT`, `CREDIT` ou `PIX`. `dadosPagamento` pode ser omitido; não é gravado nem enviado ao stub.
- **Sucesso:** `200` com o código do pedido como corpo (número puro, ex.: `1`).
- **Regras:**
  - cliente e cada produto precisam existir e estar ativos;
  - `valorUnitario` é o informado na requisição, não o do cadastro de produtos;
  - `total` = valor absoluto da soma de `valorUnitario × quantidade`;
  - o pedido nasce `REALIZADO`, com chave de pagamento, que **não é devolvida**.
- **Erros:**
  - `400`: cliente ou produto inexistente ou excluído; JSON inválido; `tipoPagamento` desconhecido;
  - `500`: `itens`, `codigoCliente`, `codigoProduto`, `quantidade` ou `valorUnitario` ausentes; `clientes` ou `produtos` fora do ar.
- **Aceitos sem erro:** `itens: []` (total `0.00`), quantidade zero ou negativa, valor negativo. Campos extras como `total` e `status` são ignorados.

### `GET /pedidos/{codigo}` — consultar

- **Sucesso:** `200` com `DetalhePedidoDTO`:

```json
{
  "codigo": 1,
  "codigoCliente": 1,
  "nome": "João da Silva",
  "cpf": "52998224725",
  "logradouro": "Rua das Flores",
  "numero": "101",
  "bairro": "Centro",
  "email": "joao.silva@email.com",
  "telefone": "82999990001",
  "dataPedido": "2027-01-01",
  "total": 25.50,
  "status": "FATURADO",
  "urlNotaFiscal": "http://...",
  "itens": [ { "codigoProduto": 1, "nome": "Smartphone Galaxy A54", "quantidade": 2, "valorUnitario": 10.00, "total": 20.00 } ]
}
```

- Campos nulos são omitidos (ex.: `urlNotaFiscal` e `codigoRastreio` antes do faturamento e do envio).
- `observacoes` e a chave de pagamento não fazem parte da resposta.
- Os dados do cliente e o nome dos produtos são consultados a cada requisição; não são os da época do pedido.
- **Erros:** `404` sem corpo se o pedido não existir; `400` se `codigo` não for numérico; `500` se o cliente ou um produto do pedido tiver sido excluído, ou se `clientes`/`produtos` estiver fora do ar.

### `POST /pedidos/pagamentos` — novo pagamento

Entrada (`AdicionarNovoPagamentoDTO`):

```json
{ "codigoPedido": 1, "dadosCartao": "4111...", "tipoPagamento": "PIX" }
```

- **Sucesso:** `204` sem corpo.
- **Efeito:** `status = REALIZADO`, `observacoes = "Novo pagamento realizado, aguardando processamento!"` e nova chave de pagamento (a anterior deixa de valer).
- Não verifica o status atual: aceita pedido em qualquer estado, inclusive `ENVIADO`, mantendo `urlNotaFiscal` e `codigoRastreio`.
- Não consulta `clientes` nem `produtos` e não publica evento.
- `dadosCartao` e `tipoPagamento` podem ser omitidos e não são gravados.
- **Erros:** `400` se o pedido não existir ou o corpo for inválido; `500` se `codigoPedido` for omitido.

### `POST /pedidos/callback-pagamentos` — retorno do pagamento

Cabeçalho obrigatório `apiKey`. Qualquer valor é aceito, inclusive vazio.

Entrada (`RecebimentoCallbackPagamentoDTO`):

```json
{ "codigo": 1, "chavePagamento": "uuid", "status": true, "observacoes": "texto" }
```

- **Sucesso:** `200` sem corpo.
- `status = true`: marca `PAGO` e publica o evento de pedido pago. `observacoes` recebido é ignorado (o valor anterior permanece).
- `status = false` **ou omitido**: marca `ERRO_PAGAMENTO` e grava `observacoes`.
- Pedido/chave não encontrados (inclusive corpo `{}`): responde `200`, só registra log.
- Não verifica o status atual e não deduplica: cada chamada com `status = true` publica um novo evento.
- **Erros:** `400` sem o cabeçalho `apiKey` ou com corpo inválido; `500` se, no pagamento aprovado, o cliente ou um produto tiver sido excluído (o pedido não muda de status e nada é publicado).
- Falha na publicação do Kafka não gera erro: responde `200` e o pedido fica `PAGO`.

## 3. Tratamento de erros

Formato (`ErroResposta`). **Os nomes dos campos não correspondem ao conteúdo:** `mensagem` leva o código do erro e `erro` leva o texto.

| Exceção | Status | `mensagem` | `campo` |
|---|---|---|---|
| `ValidationException` | `400` | `VALIDATION_ERROR` | `codigoCliente` ou `codigoProduto` |
| `PedidoNaoEncontradoException` | `400` | `ITEM_NOT_FOUND` | `codigoPedido` |

Os demais erros usam o formato padrão do Spring Boot (`timestamp`, `status`, `error`, `path`).

Para cliente inexistente, `erro` é a mensagem crua do Feign, com a URL interna e o corpo devolvido por `clientes`. Para produto, é `"Produto de código N não encontrado"`.

## 4. Observações

- A chave de pagamento não é exposta por nenhuma rota nem vai no evento. No ambiente local, quem simula o callback precisa lê-la no banco.
- Pedido inexistente responde `404` na consulta e `400` no novo pagamento.
- Não há rotas de listagem, cancelamento ou exclusão de pedidos.
