# ADR 0005 — Arquitetura hexagonal e DDD pragmático em pedidos

- **Status:** aceito
- **Data:** 2027-01-01
- **Escopo:** microserviço `pedidos`

## Contexto

A entidade JPA era também o modelo de negócio, e as regras do pedido estavam espalhadas entre o mapper HTTP, `PedidoService` e `AtualizacaoStatusPedidoService`, que dependiam direto de Feign, Kafka e Spring Data. O serviço também precisava ir para o Spring Boot 4.

## Decisão

- Três camadas: `domain`, `application` e `infrastructure` (`web`, `kafka`, `feign`, `pagamento`, `persistence`, `representation`, `config`).
- `Pedido` é o agregado, com `ItemPedido`. Criação, total, pagamento e atualização de status ficam nele, sem anotação de Spring, JPA ou Jackson; o mapeamento fica em `PedidoJpaEntity` e `ItemPedidoJpaEntity`.
- Uma porta de entrada (`PedidoUseCase`) e portas de saída para persistência, clientes, produtos, pagamento e publicação.
- A consulta e o evento de pedido pago continuam com o mesmo formato (`DetalhePedidoDTO`).
- Nenhuma regra muda, inclusive os comportamentos registrados em [MODEL.md](../domain/pedidos/MODEL.md#9-pontos-de-atenção): o domínio não valida transições, preço ou quantidade.
- O callback de pagamento continua sem transação, publicando o evento antes de gravar `PAGO`.
- Spring Boot 4.1.4 e Spring Cloud 2025.1.6. O JSON usa o Jackson 3 com os padrões do Jackson 2 (`spring.jackson.use-jackson2-defaults`), sem o módulo de compatibilidade do Jackson 2. Os limites de leitura de aninhamento (1000) e de string (20.000.000) são definidos à parte, porque esses padrões não os incluem.
- A recusa do preflight, os headers `Vary` e o `TRACE` sem corpo são mantidos por `CompatibilidadeHttpConfig`.
- Os testes anteriores foram removidos; por ora há apenas testes unitários de domínio.

## Consequências

- O domínio é testável sem Spring e sem banco.
- Há duas classes para o pedido e para o item, com conversão no `PedidoRepositoryAdapter`; um campo mutável novo precisa ser incluído na cópia.
- Nos logs, o `404` de `clientes` ou `produtos` que vira `500` aparece como `ClienteNaoEncontradoException` ou `ProdutoNaoEncontradoException`, com o `FeignException` como causa.
- Web, Kafka, Feign, persistência e subida do contexto ficam sem teste automatizado, incluindo os limites de leitura e a compatibilidade HTTP.
- Diferenças do Boot 4 que permanecem, todas em requisições já recusadas ou sem efeito para o cliente: linha de requisição grande demais responde `414` (antes `400`); corpo de formulário com mais de 1000 parâmetros responde `400` e multipart com mais de 50 partes ou cabeçalho de parte grande responde `413` (antes `415`).
- `OPTIONS` com `Accept: text/html` em caminho inexistente não traz mais o header `Allow`.
- Há duas diferenças na leitura do JSON quando o conteúdo vem **depois de todos os campos** de um objeto, no corpo HTTP, nas mensagens Kafka e nas respostas de `clientes` e `produtos`. O Jackson 2.19 construía o record assim que recebia o último campo e apenas pulava o resto; o Jackson 3.1 removeu esse atalho ([databind#4690](https://github.com/FasterXML/jackson-databind/issues/4690)) e lê o objeto até o fim:
  - uma string com mais de 20.000.000 de caracteres em campo desconhecido, antes ignorada, agora é recusada (o pedido é recusado ou a mensagem descartada);
  - um campo repetido, antes erro (`500` no HTTP), agora é aceito e vale o último valor. Neste caso o serviço ficou mais permissivo.
- Não há opção do Jackson que restaure o atalho. Aumentar o limite de string, ignorar campos desconhecidos por anotação ou trocar os records por classes com setters aceitaria o que antes era recusado; rejeitar todo campo repetido recusaria o que antes era aceito; um desserializador próprio não compensa.
