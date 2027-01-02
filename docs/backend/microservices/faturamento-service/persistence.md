# Persistência — faturamento

## 1. Visão geral

O serviço não tem banco de dados: não há dependência de JPA, JDBC ou Flyway em `faturamento/pom.xml`, nem entidades, repositórios ou migrações. `Pedido`, `Cliente` e `ItemPedido` existem só em memória durante o processamento.

O único dado que o serviço grava é o PDF da nota, como objeto no MinIO:

| Item | Valor |
|---|---|
| Bucket | `icompras.faturas` (`minio.bucket-name`) |
| Nome do objeto | `notafiscal_pedido_<codigo>.pdf` (`Pedido#nomeArquivoNotaFiscal`) |
| Content-Type | `application/pdf` |
| Escrita | `MinioArmazenamentoArquivos#enviar` |

- O bucket não é criado pelo serviço.
- Reprocessar o mesmo pedido grava sobre o mesmo nome (verificado em execução). Não há versionamento configurado pelo serviço.
- Sem `codigo` no evento, o arquivo é `notafiscal_pedido_null.pdf`.
- O serviço não remove objetos nem define prazo de retenção.
- A URL não é guardada aqui; ela segue no evento. No `pedidos`, `AtualizacaoStatusPedidoService#atualizarStatus` a grava em `pedidos.url_nf` (`icompras-servicos/database/schema.sql`).

O MinIO local está em `icompras-servicos/bucket/docker-compose.yml`.

## 2. Banco de dados

Não há.

## 3. Entidades e tabelas

Não há.

## 4. Repositórios

Não há.

## 5. Consultas e operações relevantes

Além do envio, apenas a geração de URL pré-assinada (`MinioArmazenamentoArquivos#obterUrl`).

## 6. Migrações

Não há.
