# iCompras Microservices

Sistema de pedidos de e-commerce em microsserviços. Os serviços se comunicam por Kafka e por Feign. O fluxo vai de pedido a pagamento, nota fiscal em PDF e código de rastreio.

## Stack
- Java 21, Maven (wrapper `./mvnw` em cada serviço, não há pom agregador)
- Spring Boot 4.1.4 nos cinco serviços; Spring Cloud 2025.1.6 em `pedidos`
- PostgreSQL 17.4 + Spring Data JPA, Flyway (só `clientes` e `produtos`), MapStruct, Lombok
- Kafka, MinIO, JasperReports (`faturamento`), OpenFeign (`pedidos`)
- Testes: JUnit 6 (Jupiter) e AssertJ, só de domínio

## Commands
Rode dentro da pasta do serviço (`cd <serviço>`).
- Infra: `docker compose up -d` em `icompras-servicos/{database,broker,bucket}`
- Run locally: `./mvnw spring-boot:run`
- Lint: não existe
- Build: `./mvnw clean package -DskipTests`
- Tests: `./mvnw test` | One test: `./mvnw test -Dtest=ClasseTest#metodo`
- Os testes não precisam de infraestrutura. Para rodar, `clientes`, `produtos` e `pedidos` precisam de Postgres em `localhost:5555` com os databases `icomprasclientes`, `icomprasprodutos` e `icompraspedidos`.
- `faturamento` só compila com JDK 21. No JDK 25 o Lombok falha.

## Structure
Cada serviço segue a arquitetura hexagonal, com os pacotes `domain` (regras, sem framework), `application` (casos de uso e portas em `port/in` e `port/out`) e `infrastructure` (adaptadores e configuração). As decisões estão em `docs/adr/`.

- `clientes/` (8082), `produtos/` (8081): CRUD com Flyway
- `pedidos/` (8080): orquestrador, Feign, producer e consumer Kafka
- `faturamento/` (8083): gera o PDF da nota e envia ao MinIO, sem banco
- `logistica/` (8084): gera o código de rastreio, sem banco
- `icompras-servicos/`: docker compose (Postgres :5555, Kafka :29092, Kafka UI :8090, MinIO :9000/:9001) e `database/schema.sql`

## Rules of this project
- Base branch: `develop`. A `master` só recebe merge por PR.
- Tópicos Kafka: `icompras.pedidos-pagos` → `icompras.pedidos-faturados` → `icompras.pedidos-enviados`. Os contratos de evento são duplicados em cada serviço.
- Status do pedido: REALIZADO → PAGO → FATURADO → ENVIADO. Pagamento com falha vai para ERRO_PAGAMENTO e pode tentar de novo em `POST /pedidos/pagamentos`.
- Flyway cuida do schema de `clientes` e `produtos` (`ddl-auto: none`). O schema de `pedidos` vem de `database/schema.sql`.
- O serviço bancário é um stub. O callback de pagamento é `POST /pedidos/callback-pagamentos`.
- Os databases não são criados sozinhos. Rode `database/schema.sql`.
- Há só testes unitários de domínio (`src/test/java/.../domain`). Não há testes de integração.

## Documentation
Mudou o código, atualize a doc na mesma branch. A tarefa só termina com a doc conferida.

Domínios e serviços:
| Domínio (`docs/domain/`) | Serviços (`docs/backend/microservices/`) |
|---|---|
| `cliente` | `clientes-service` |
| `produtos` | `produtos-service` |
| `pedidos` | `pedidos-service`, `faturamento-service`, `logistica-service` |

O que atualizar:
| Mudou | Arquivo |
|---|---|
| Rota, request, response, erro HTTP | `<serviço>/api.md` |
| Entidade, tabela, query, migration, arquivo no MinIO | `<serviço>/persistence.md` |
| Tópico, evento, Feign, serviço externo | `<serviço>/integrations.md` (dos dois lados) |
| Pacotes, componentes, configuração, dependência | `<serviço>/architecture.md` |
| Regra de negócio, estado, fluxo, entidade | `docs/domain/<domínio>/MODEL.md` |
| Termo novo ou com outro sentido | `docs/domain/<domínio>/GLOSSARY.md` |

- Domínio novo: crie `GLOSSARY.md` e `MODEL.md` com as mesmas seções de `docs/domain/pedidos/`.
- Serviço novo: crie `api.md`, `architecture.md`, `integrations.md` e `persistence.md` em `docs/backend/microservices/<nome>-service/`, com as mesmas seções de `pedidos-service`. Se algo não existe (ex.: sem banco), escreva isso no arquivo.
- Domínio ou serviço novo entra na tabela acima.
- Escreva o que o código faz, conferido no código. O que não foi verificado fica marcado como tal.
- Refactor ou teste que não muda nada do que está documentado: não mexa na doc e diga isso no PR.

## How to test by hand
- Fluxo completo, passo a passo: seção "Fluxo de Teste Manual" do `README.md`.
- Postgres: `localhost:5555`, `postgres`/`postgres` (dev local). MinIO Console: `localhost:9001`.
