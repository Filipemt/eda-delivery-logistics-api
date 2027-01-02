# API — produtos

## 1. Visão geral

API REST do cadastro de produtos. Base: `http://localhost:8081/produtos`. JSON na entrada e na saída. Sem autenticação ou autorização.

Referências: `ProdutoController`, DTOs em `infrastructure/web/dto` e `GlobalExceptionHandler`.

### Resposta de produto (`ProdutoResponse`)

```json
{
  "codigo": 5,
  "nome": "Mouse Gamer Logitech G203",
  "valorUnitario": 129.90
}
```

O campo `ativo` não é exposto.

### Validações de entrada

| Campo | `POST` e `PUT` (`ProdutoRequest`) | `PATCH` (`ProdutoPatchRequest`) |
|---|---|---|
| `nome` | obrigatório, não em branco, máx. 100 | opcional, máx. 100 |
| `valorUnitario` | obrigatório, maior que zero | opcional, maior que zero |

- `valorUnitario` não tem validação de casas decimais nem de valor máximo. O banco arredonda para 2 casas (`decimal(16,2)`): `10.999` vira `11.00` e `0.001` vira `0.00`.
- A resposta de `POST`, `PUT` e `PATCH` traz o valor como foi recebido, não o arredondado (ex.: `POST` responde `0.001`; a consulta seguinte mostra `0.0`).
- Texto numérico em `valorUnitario` (`"12.5"`) e número em `nome` (`123`) são convertidos e aceitos.
- Campos desconhecidos, incluindo `codigo` e `ativo`, são ignorados.

## 2. Endpoints

### `POST /produtos` — criar

- **Entrada:** `ProdutoRequest`.
- **Sucesso:** `201` com `ProdutoResponse`. Não envia cabeçalho `Location`.
- **Erros:** `400` (validação ou corpo ilegível), `415` (`Content-Type` não suportado), `500` (`valorUnitario` a partir de 10¹⁴ estoura a coluna).
- Não há verificação de duplicidade: nomes repetidos criam registros distintos.

### `GET /produtos` — listar

Retorna somente produtos ativos.

| Parâmetro | Comportamento |
|---|---|
| `nome` | contém o texto, sem diferenciar maiúsculas; **diferencia acentos** |
| `page` | padrão `0`; negativo é tratado como `0` |
| `size` | padrão `20`; `0` ou não numérico usa o padrão; acima de `2000` é limitado a `2000` (padrão do Spring Data, sem configuração no projeto) |
| `sort` | padrão `nome,asc` |

- `nome` vazio ou só com espaços é ignorado.
- `%` e `_` em `nome` não são escapados e atuam como curingas do `LIKE`.
- Página além do fim responde `200` com `content` vazio.
- **Sucesso:** `200` com a serialização padrão de `Page` do Spring (`content`, `totalElements`, `totalPages`, `number`, `size`, `pageable`, `sort`, `first`, `last`, `empty`, `numberOfElements`).
- **Erros:** `sort` com propriedade inexistente responde `500`. A propriedade `ativo`, embora não exposta, é aceita em `sort`.

### `GET /produtos/{codigo}` — consultar

- **Sucesso:** `200` com `ProdutoResponse`.
- **Erros:** `404` se não existir ou estiver excluído; `400` se `codigo` não for um número inteiro no intervalo de `Long`.

### `PUT /produtos/{codigo}` — atualizar

- **Entrada:** `ProdutoRequest`.
- **Sucesso:** `200` com `ProdutoResponse`.
- **Erros:** `400`, `404`, `500` (estouro de `valorUnitario`, pela mesma coluna do `POST`; não executado para `PUT`).
- O corpo é validado antes da busca: corpo inválido com código inexistente responde `400`.

### `PATCH /produtos/{codigo}` — atualizar parcialmente

- **Entrada:** `ProdutoPatchRequest`. Campo omitido ou `null` mantém o valor atual; `{}` responde `200` sem alterar dados.
- `nome` vazio ou só com espaços é **aceito e gravado**.
- **Sucesso:** `200` com `ProdutoResponse`.
- **Erros:** `400`, `404`.

### `DELETE /produtos/{codigo}` — excluir

- Marca `ativo = false`; o registro permanece no banco.
- **Sucesso:** `204` sem corpo.
- **Erros:** `404` se não existir ou já estiver excluído.

## 3. Tratamento de erros

Formato (`ErroResposta`). **Os nomes dos campos não correspondem ao conteúdo:** `mensagem` leva o código do erro e `erro` leva o texto.

```json
{ "mensagem": "PRODUTO_NOT_FOUND", "campo": "codigo", "erro": "Produto de código 999999 não encontrado" }
```

| Exceção | Status | `mensagem` | `campo` |
|---|---|---|---|
| `MethodArgumentNotValidException` | `400` | `VALIDATION_ERROR` | um campo inválido (só um é retornado, mesmo havendo vários) |
| `HttpMessageNotReadableException` | `400` | `VALIDATION_ERROR` | `null` |
| `ProdutoNaoEncontradoException` | `404` | `PRODUTO_NOT_FOUND` | `codigo` |

Os demais erros (`400` de tipo no caminho, `404` de rota, `405`, `415`, `500`) usam o formato padrão do Spring Boot (`timestamp`, `status`, `error`, `path`). Ao rodar com `./mvnw spring-boot:run`, com o devtools ativo, a resposta inclui também `message` e o stack trace em `trace`, e o `500` de estouro mostra o erro do banco e o SQL. No JAR empacotado esses dois campos não aparecem.

## 4. Observações

- `/produtos/` (com barra final) responde `404`.
- Corpo ausente em `POST` responde `400` com "Corpo da requisição inválido".
