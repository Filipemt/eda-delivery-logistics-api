# API — clientes

## 1. Visão geral

API REST do cadastro de clientes. Base: `http://localhost:8082/clientes`. JSON na entrada e na saída. Sem autenticação ou autorização.

Referências: `ClienteController`, DTOs em `infrastructure/web/dto` e `GlobalExceptionHandler`.

### Resposta de cliente (`ClienteResponse`)

```json
{
  "codigo": 1,
  "nome": "João da Silva",
  "cpf": "52998224725",
  "logradouro": "Rua das Flores",
  "numero": "101",
  "bairro": "Centro",
  "email": "joao.silva@email.com",
  "telefone": "82999990001"
}
```

O campo `ativo` não é exposto.

### Validações de entrada

| Campo | `POST` e `PUT` (`ClienteRequest`) | `PATCH` (`ClientePatchRequest`) |
|---|---|---|
| `nome` | obrigatório, não em branco, máx. 150 | opcional, máx. 150 |
| `cpf` | obrigatório, `@CpfValido` | opcional, `@CpfValido` |
| `logradouro` | opcional, máx. 100 | igual |
| `numero` | opcional, máx. 10 | igual |
| `bairro` | opcional, máx. 100 | igual |
| `email` | opcional, `@Email`, máx. 150 | igual |
| `telefone` | opcional, máx. 20 | igual |

O CPF é aceito com a máscara `000.000.000-00`, só com o hífen (`000000000-00`) ou sem máscara, e é gravado só com dígitos. Espaços como separador são recusados.

## 2. Endpoints

### `POST /clientes` — criar

- **Entrada:** `ClienteRequest`.
- **Sucesso:** `201` com `ClienteResponse`. Não envia cabeçalho `Location` (o controller não o define).
- **Erros:** `400` (validação ou corpo ilegível), `409` (CPF já cadastrado, inclusive em cliente excluído).

### `GET /clientes` — listar

Retorna somente clientes ativos.

| Parâmetro | Comportamento |
|---|---|
| `nome` | contém o texto, sem diferenciar maiúsculas |
| `email` | contém o texto, sem diferenciar maiúsculas |
| `cpf` | igualdade, após remover `.` e `-` |
| `page` | padrão `0` |
| `size` | padrão `20`; acima de `2000` é limitado a `2000` (padrão do Spring Data, sem configuração no projeto) |
| `sort` | padrão `nome,asc` |

- Filtros ausentes ou só com espaços são ignorados; quando informados juntos, combinam com `E`.
- `%` e `_` em `nome` e `email` não são escapados e atuam como curingas do `LIKE`.
- **Sucesso:** `200` com a serialização padrão de `Page` do Spring (`content`, `totalElements`, `totalPages`, `number`, `size`, `pageable`, `sort`, `first`, `last`, `empty`, `numberOfElements`).
- **Erros:** `sort` com propriedade inexistente responde `500`.

### `GET /clientes/{codigo}` — consultar

- **Sucesso:** `200` com `ClienteResponse`.
- **Erros:** `404` se não existir ou estiver excluído; `400` se `codigo` não for numérico.

### `PUT /clientes/{codigo}` — atualizar

- **Entrada:** `ClienteRequest`. Substitui todos os campos: opcional omitido vira `null`.
- **Sucesso:** `200` com `ClienteResponse`.
- **Erros:** `400`, `404`, `409` (CPF alterado para um já cadastrado).

### `PATCH /clientes/{codigo}` — atualizar parcialmente

- **Entrada:** `ClientePatchRequest`. Campo omitido ou `null` mantém o valor atual; não é possível gravar `null` por aqui.
- `nome` vazio ou só com espaços é aceito e gravado. `cpf` vazio é recusado.
- **Sucesso:** `200` com `ClienteResponse`.
- **Erros:** `400`, `404`, `409`.

### `DELETE /clientes/{codigo}` — excluir

- Marca `ativo = false`; o registro permanece no banco.
- **Sucesso:** `204` sem corpo.
- **Erros:** `404` se não existir ou já estiver excluído.

## 3. Tratamento de erros

Formato (`ErroResposta`). **Os nomes dos campos não correspondem ao conteúdo:** `mensagem` leva o código do erro e `erro` leva o texto.

```json
{ "mensagem": "CLIENTE_DUPLICADO", "campo": "cpf", "erro": "Já existe cliente cadastrado com o CPF 00000000000" }
```

| Exceção | Status | `mensagem` | `campo` |
|---|---|---|---|
| `MethodArgumentNotValidException` | `400` | `VALIDATION_ERROR` | primeiro campo inválido (só um é retornado) |
| `HttpMessageNotReadableException` | `400` | `VALIDATION_ERROR` | `null` |
| `ClienteNaoEncontradoException` | `404` | `CLIENTE_NOT_FOUND` | `codigo` |
| `ClienteJaExistenteException` | `409` | `CLIENTE_DUPLICADO` | `cpf` |

Os demais erros usam o formato padrão do Spring Boot (`timestamp`, `status`, `error`, `path`). Ao rodar com `./mvnw spring-boot:run`, com o devtools ativo, essa resposta inclui o stack trace no campo `trace`; no JAR empacotado, não.

## 4. Observações

- A mensagem de `409` devolve o CPF informado.
- Corpo com `Content-Type` não suportado (testado com `text/plain`) responde `415` no formato padrão do Spring Boot.
