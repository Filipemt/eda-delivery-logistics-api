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
- Diferenças do Boot 4 que permanecem, todas em requisições já recusadas ou sem efeito para o cliente: linha de requisição grande demais responde `414` (antes `400`); corpo de formulário com mais de 1000 parâmetros responde `400` e multipart com mais de 50 partes ou cabeçalho de parte grande responde `413` (antes `415`); a ordem dos métodos no header `Allow` da rota de callback mudou.
