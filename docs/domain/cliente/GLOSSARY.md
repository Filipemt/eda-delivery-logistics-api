# Glossário — Cliente

## Visão geral

Cadastro das pessoas para quem os pedidos são feitos. É mantido pelo microserviço `clientes`; `pedidos` e `faturamento` usam os seus dados.

## Termos

| Termo | Definição | Observações |
|---|---|---|
| Cliente | Registro com código, nome, CPF, endereço, contato e situação | Modelo `Cliente` (domínio), tabela `clientes` |
| Código | Identificador numérico gerado pelo banco | É o que `pedidos` guarda como `codigoCliente` |
| Nome | Nome do cliente | Até 150 caracteres |
| CPF | Documento de 11 dígitos, único no cadastro | Tipo `Cpf`; gravado sem `.` e `-` |
| Logradouro, número, bairro | Campos de endereço, todos opcionais | Não há tipo "Endereço", nem cidade, UF ou CEP |
| E-mail, telefone | Campos de contato, opcionais | E-mail não é único |
| Ativo | Indica se o cliente é visível nas consultas | Começa `true`; não aparece na resposta da API |
| Desativar | Ação que torna `ativo = false` | `Cliente#desativar`; é o que o `DELETE` faz |
| Filtro | Critérios de listagem: nome, CPF e e-mail | Parâmetros de `GET /clientes`, aplicados por `ClienteSpecification` |

## Relacionamentos entre conceitos

- Cada cliente tem um CPF; um CPF pertence a no máximo um registro, ativo ou não.
- Um pedido referencia o cliente pelo código (`pedidos/.../model/Pedido.java`). Não há chave estrangeira, pois os bancos são separados.

## Observações

- "Excluir" (API, `deletar`) significa desativar; o registro não é removido.
- `Cliente` em `faturamento/.../model/Cliente.java` é outro formato: sem código e sem situação.
- `ClientesClient`, em `pedidos`, é um cliente HTTP (Feign), não o conceito de negócio.
