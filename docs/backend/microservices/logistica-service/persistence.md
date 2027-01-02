# Persistência — logistica

## 1. Visão geral

O serviço não persiste dados. `logistica/pom.xml` não tem dependência de banco, JPA ou migração, e `application.yml` não tem `datasource`.

## 2. Banco de dados

Não há.

## 3. Entidades e tabelas

Não há. `AtualizacaoFaturamentoDTO` e `AtualizacaoEnvioPedido` são contratos de mensagem, não entidades.

O código de rastreio gerado aqui é gravado pelo `pedidos`, na coluna `pedidos.codigo_rastreio` (`icompras-servicos/database/schema.sql`), ao consumir o evento de envio.

## 4. Repositórios

Não há.

## 5. Consultas e operações relevantes

Não há. O único estado mantido para o serviço fora da memória é o offset do grupo `icompras-logistica`, no Kafka.

## 6. Migrações

Não há.
