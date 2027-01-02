# Glossário — Produtos

## Visão geral

Cadastro dos itens que podem entrar em um pedido. É mantido pelo microserviço `produtos`; `pedidos` e `faturamento` usam os seus dados.

## Termos

| Termo | Definição | Observações |
|---|---|---|
| Produto | Registro com código, nome, valor unitário e situação | `Produto` no domínio, `ProdutoJpaEntity` na tabela `produtos` |
| Código | Identificador numérico gerado pelo banco | É o que `pedidos` guarda como `codigoProduto` |
| Nome | Nome do produto | Até 100 caracteres; não é único |
| Valor unitário | Preço de uma unidade no cadastro | `BigDecimal`, 2 casas no banco; sem campo de moeda |
| Ativo | Indica se o produto é visível nas consultas | Começa `true`; não aparece na resposta da API |
| Desativar | Ação que torna `ativo = false` | `Produto#desativar`; é o que o `DELETE` faz |
| Filtro | Critério de listagem: nome | Parâmetro `nome`; `ProdutoSpecification.comFiltros` |

## Relacionamentos entre conceitos

- Um item de pedido referencia o produto pelo código (`pedidos/.../model/ItemPedido.java`). Não há chave estrangeira, pois os bancos são separados.

## Observações

- "Valor unitário" tem duas origens: o do cadastro (`Produto`, neste domínio) e o do item de pedido (`ItemPedido`, informado na requisição do pedido). O código não os compara.
- "Excluir" (API, `deletar`) significa desativar; o registro não é removido.
- Não há no código conceitos de estoque, categoria, descrição ou SKU.
- `ProdutosClient`, em `pedidos`, é um cliente HTTP (Feign), não o conceito de negócio.
