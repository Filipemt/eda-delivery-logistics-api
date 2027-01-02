# API — logistica

## 1. Visão geral

O serviço não expõe API própria: não há `@RestController` nem `@Controller` no código. A comunicação é feita só por Kafka (ver [integrations.md](integrations.md)).

## 2. Endpoints

Não há. O Tomcat sobe na porta `8084` por causa de `spring-boot-starter-webmvc`; em execução, `GET /` respondeu `404` no formato padrão do Spring Boot. Não há Actuator nem rota de health.

## 3. Tratamento de erros

Não há tratamento de erros HTTP no código. Os erros de mensagem estão em [integrations.md](integrations.md#6-tratamento-de-falhas).

## 4. Observações

Não há autenticação nem autorização configurada.
