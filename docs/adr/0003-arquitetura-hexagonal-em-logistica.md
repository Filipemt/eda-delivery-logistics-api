# ADR 0003 — Arquitetura hexagonal e DDD pragmático em logistica

- **Status:** aceito
- **Data:** 2027-01-01
- **Escopo:** microserviço `logistica`

## Contexto

A geração do rastreio estava em um serviço preso ao Spring e dependia direto do publisher Kafka. Os contratos de mensagem e o status ficavam misturados em pacotes de modelo. A estrutura segue a adotada em `produtos` (ADR 0001).

## Decisão

- Três camadas: `domain`, `application` e `infrastructure` (`messaging` e `config`).
- `EnvioPedido` e `StatusPedido` não têm anotação de Spring ou Jackson.
- Porta de entrada `EnvioPedidoUseCase` e porta de saída `EnvioPedidoPublisher`.
- `EnvioPedido` não valida o código do pedido: uma mensagem sem `codigo` continua gerando o evento de envio, como antes.
- Sem Value Object para o código de rastreio, domain services ou eventos de domínio.
- O serviço passa a Spring Boot 4.1.4 e Jackson 3, com o `JsonMapper` partindo dos padrões do Jackson 2. Os limites de leitura de aninhamento (1000) e de string (20.000.000) são definidos à parte, porque esses padrões não os incluem.
- Tópicos, grupo, chave e JSON não mudam.
- Os testes anteriores foram removidos; por ora há apenas testes unitários de domínio.

## Consequências

- A regra do envio é testável sem Spring e sem Kafka.
- Há um tipo de domínio e um DTO de saída com os mesmos dados, convertidos no publisher.
- O nome das classes nos logs muda, assim como o pacote das exceções do Jackson.
- A biblioteca `kafka-clients` 4.2 traz outros padrões, como `linger.ms` de 5 ms no produtor (antes 0).
- Consumo, publicação, serialização e subida do contexto ficam sem teste automatizado.
