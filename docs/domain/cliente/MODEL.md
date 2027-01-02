# Modelo Atual — Cliente

> `…/` abrevia `clientes/src/main/java/com/filipecode/icompras/clientes/`.

## 1. Visão geral

Mantém o cadastro de clientes usado na criação de pedidos e na nota fiscal. A manutenção fica no microserviço `clientes`.

## 2. Principais conceitos

Cliente, CPF e situação (ativo ou inativo). Definições no [glossário](GLOSSARY.md).

## 3. Entidades e relacionamentos

Uma entidade, `Cliente`: `codigo`, `nome`, `cpf`, `logradouro`, `numero`, `bairro`, `email`, `telefone`, `ativo`. Não se relaciona com outras entidades dentro do serviço. Fora dele, o pedido guarda apenas o código do cliente.

## 4. Regras de negócio

| # | Regra | Quando | Comportamento | Implementação |
|---|---|---|---|---|
| 1 | Nome obrigatório | criação e atualização total | `400` se ausente ou em branco | `…/domain/Cliente.java`; `…/infrastructure/web/dto/ClienteRequest.java` |
| 2 | CPF obrigatório e válido | criação e atualização total; na parcial, só se informado | `400` se inválido (`@CpfValido`) | `Cliente`, `Cpf#isValido`; `ClienteRequest`, `ClientePatchRequest` |
| 3 | CPF normalizado | sempre que um `Cpf` é criado | remove `.` e `-` | `…/domain/Cpf.java` |
| 4 | CPF único | criação; atualização quando o CPF muda | `409`; inativos também contam | `ClienteService#validarCpfUnico`, `#validarCpfUnicoSeAlterado`; `unique` em `V1` |
| 5 | Exclusão lógica | `DELETE` | `ativo = false` | `ClienteService#deletar`, `Cliente#desativar` |
| 6 | Inativo é invisível | consulta, listagem, atualização e exclusão | `404` ou ausente da lista | `ClienteJpaRepository#findByCodigoAndAtivoTrue`, `ClienteSpecification#clienteAtivo` |
| 7 | Atualização total substitui tudo | `PUT` | opcionais omitidos viram `null` | `Cliente#atualizarDados` |
| 8 | Atualização parcial preserva omitidos | `PATCH` | só altera campos não nulos | `Cliente#atualizarDadosParciais` |
| 9 | Tamanhos e e-mail | criação e atualizações | `400` | `Cliente`, `FormatoEmail`; anotações `@Size` e `@Email` nos DTOs |
| 10 | Pedido exige cliente ativo | criação de pedido | `404` de `clientes` vira erro de validação | `pedidos/.../validator/PedidoValidator.java#validarCliente` |

## 5. Fluxos de negócio

**Cadastro**
1. Valida os campos.
2. Normaliza o CPF.
3. Recusa se o CPF já existir.
4. Grava com `ativo = true`.

**Atualização**
1. Busca o cliente ativo pelo código.
2. Se o CPF mudou, verifica duplicidade.
3. Aplica a alteração total ou parcial e grava.

**Exclusão**
1. Busca o cliente ativo.
2. Desativa e grava.

**Uso em um pedido** (em `pedidos` e `faturamento`)
1. Na criação, `pedidos` consulta o cliente.
2. Após o pagamento confirmado, consulta de novo e envia os dados no evento.
3. `faturamento` coloca os dados na nota fiscal.

## 6. Estados e transições

| De | Para | Gatilho |
|---|---|---|
| (novo) | Ativo | criação |
| Ativo | Inativo | `DELETE /clientes/{codigo}` |

Não há transição de Inativo para Ativo no código da aplicação.

## 7. Eventos e integrações

O serviço `clientes` não publica nem consome eventos. Integrações em [integrations.md](../../backend/microservices/clientes-service/integrations.md).

## 8. Persistência

Tabela `clientes` no database `icomprasclientes`. Ver [persistence.md](../../backend/microservices/clientes-service/persistence.md).

## 9. Pontos de atenção

Comportamentos atuais, sem juízo de qual deveria ser a regra.

1. **CPF de cliente excluído fica bloqueado.** Não é possível recadastrar nem reativar pela API.
2. **`PATCH` aceita nome vazio ou em branco**, apesar de `PUT` e `POST` exigirem nome.
3. **E-mail vazio (`""`) é aceito** e gravado como texto vazio.
4. **44 dos 50 CPFs de exemplo da `V2` têm dígitos verificadores inválidos.** Um `PUT` que reenvie o CPF de um desses clientes é recusado com `400`.
5. **Pedido de cliente excluído depois da criação:** pelo código, as consultas em `PedidoService#carregarDadosCliente` recebem `404` sem tratamento, afetando a consulta do pedido e o processamento do pagamento confirmado. *Inferido da leitura; não executado.*
6. **Criações simultâneas com o mesmo CPF:** a verificação é separada da gravação; a restrição `unique` impede a duplicata, mas a violação não é tratada pelo `GlobalExceptionHandler`. *Inferido da leitura; não executado.*
7. **Dados pessoais** (CPF, endereço, e-mail, telefone) são expostos sem autenticação e copiados para o evento de pedido pago.

### Dúvidas em aberto

- A exclusão lógica pretende permitir reativação ou recadastro?
- Os CPFs inválidos e o seed em qualquer ambiente são intencionais?
- Nome vazio via `PATCH` é intencional?

## 10. Referências na implementação

- `…/domain/Cliente.java`, `Cpf.java`, `FormatoEmail.java`
- `…/application/ClienteService.java` e `…/application/port/`
- `…/infrastructure/web/ClienteController.java`, `GlobalExceptionHandler.java` e `…/infrastructure/web/dto/`
- `…/infrastructure/persistence/`
- `clientes/src/main/resources/application.yml` e `db/migration/`
- Testes em `clientes/src/test/java/com/filipecode/icompras/clientes/domain/`
