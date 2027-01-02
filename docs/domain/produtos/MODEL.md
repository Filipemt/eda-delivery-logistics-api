# Modelo Atual — Produtos

> `…/` abrevia `produtos/src/main/java/com/filipecode/icompras/produtos/`.

## 1. Visão geral

Mantém o cadastro de produtos consultado na criação de pedidos e cujo nome aparece nos dados do pedido. A manutenção fica no microserviço `produtos`.

## 2. Principais conceitos

Produto, valor unitário e situação (ativo ou inativo). Definições no [glossário](GLOSSARY.md).

## 3. Entidades e relacionamentos

Uma entidade, `Produto`: `codigo`, `nome`, `valorUnitario`, `ativo`. Não se relaciona com outras entidades dentro do serviço. Fora dele, o item de pedido guarda o código do produto, além de quantidade e valor unitário próprios.

## 4. Regras de negócio

| # | Regra | Quando | Comportamento | Implementação |
|---|---|---|---|---|
| 1 | Nome obrigatório | criação e atualização total | `400` se ausente ou em branco | `…/infrastructure/web/dto/ProdutoRequest.java`, `Produto#atualizarDados` |
| 2 | Nome até 100 caracteres | criação e atualizações | `400` | `@Size` nos DTOs e `…/domain/Produto.java` |
| 3 | Valor unitário obrigatório | criação e atualização total | `400` se ausente | `ProdutoRequest`, `Produto#atualizarDados` |
| 4 | Valor unitário maior que zero | criação e atualizações (na parcial, se informado) | `400`; verificado antes do arredondamento | `@Positive` nos DTOs e `…/domain/Produto.java` |
| 5 | Exclusão lógica | `DELETE` | `ativo = false` | `ProdutoService#deletar`, `Produto#desativar` |
| 6 | Inativo é invisível | consulta, listagem, atualização e exclusão | `404` ou ausente da lista | `ProdutoJpaRepository#findByCodigoAndAtivoTrue`, `ProdutoSpecification#produtoAtivo` |
| 7 | Atualização total substitui os dados | `PUT` | troca nome e valor | `Produto#atualizarDados` |
| 8 | Atualização parcial preserva omitidos | `PATCH` | só altera campos não nulos | `Produto#atualizarDadosParciais` |
| 9 | Pedido exige produto ativo | criação de pedido | `404` de `produtos` vira erro de validação | `pedidos/.../validator/PedidoValidator.java#validarItem` |

As regras 1 a 4 são invariantes de `Produto` e também estão nos DTOs, que respondem o `400`. A reconstituição a partir do banco (`Produto.reconstituir`) não valida.

## 5. Fluxos de negócio

**Cadastro**
1. Valida os campos.
2. Grava com `ativo = true`.

**Atualização**
1. Valida os campos.
2. Busca o produto ativo pelo código.
3. Aplica a alteração total ou parcial e grava.

**Exclusão**
1. Busca o produto ativo.
2. Desativa e grava.

**Uso em um pedido** (em `pedidos`; lido no código)
1. Na criação, consulta cada produto para confirmar que existe.
2. Após o pagamento confirmado, e na consulta do pedido, busca o nome de cada produto.
3. No pagamento confirmado, o nome segue no evento para `faturamento`.

## 6. Estados e transições

| De | Para | Gatilho |
|---|---|---|
| (novo) | Ativo | criação |
| Ativo | Inativo | `DELETE /produtos/{codigo}` |

Não há transição de Inativo para Ativo no código da aplicação.

## 7. Eventos e integrações

O serviço `produtos` não publica nem consome eventos. Integrações em [integrations.md](../../backend/microservices/produtos-service/integrations.md).

## 8. Persistência

Tabela `produtos` no database `icomprasprodutos`. Ver [persistence.md](../../backend/microservices/produtos-service/persistence.md).

## 9. Pontos de atenção

Comportamentos atuais, sem juízo de qual deveria ser a regra.

Confirmados em execução:

1. **Valor unitário zero pode ser gravado.** `0.001` passa em "maior que zero" e o banco arredonda para `0.00`.
2. **Resposta diferente do gravado.** `POST`, `PUT` e `PATCH` devolvem o valor sem o arredondamento aplicado pelo banco.
3. **`PATCH` aceita nome vazio ou em branco**, apesar de `PUT` e `POST` exigirem nome.
4. **Valor muito grande** (a partir de 10¹⁴) passa na validação e resulta em `500`.

Inferidos da leitura, não executados:

5. **O preço do pedido não vem do cadastro.** `pedidos` usa o `valorUnitario` enviado na requisição e não o compara com o do produto (`PedidoMapper#calcularTotal`, `PedidoValidator#validarItem`).
6. **Produto excluído depois da criação do pedido:** `PedidoService#carregarDadosProduto` recebe `404` sem tratamento, afetando a consulta do pedido e o processamento do pagamento confirmado.
7. **Nome alterado depois da criação do pedido:** como o nome não é guardado no item, consultas e eventos posteriores usam o nome atual.
8. **Atualizações simultâneas do mesmo produto:** não há controle de versão; a última gravação pode sobrescrever a anterior.

### Dúvidas em aberto

- A exclusão lógica pretende permitir reativação?
- O preço informado pelo cliente do pedido, sem conferência com o cadastro, é intencional?
- Nome vazio via `PATCH` e preço arredondado para zero são intencionais?
- O seed da `V2` deve ser aplicado em qualquer ambiente?

## 10. Referências na implementação

- `…/domain/Produto.java`, `…/domain/ProdutoNaoEncontradoException.java`
- `…/application/ProdutoService.java` e `…/application/port/`
- `…/infrastructure/web/` (`ProdutoController`, DTOs, `ProdutoWebMapper`, `GlobalExceptionHandler`)
- `…/infrastructure/persistence/` (`ProdutoJpaEntity`, `ProdutoRepositoryAdapter`, `ProdutoJpaRepository`, `ProdutoSpecification`)
- `produtos/src/main/resources/application.yml` e `db/migration/`
- Testes em `produtos/src/test/java/com/filipecode/icompras/produtos/domain/`
