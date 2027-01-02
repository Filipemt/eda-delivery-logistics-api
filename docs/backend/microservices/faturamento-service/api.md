# API — faturamento

## 1. Visão geral

Duas rotas de acesso direto ao bucket de notas, em `http://localhost:8083/bucket`. Sem autenticação ou autorização. Nenhum outro microserviço do repositório as chama. A geração da nota não é acionada por HTTP (ver [integrations.md](integrations.md)).

Referências: `BucketController#uploadFile` e `#getUrl`, `ArquivoUseCase#enviar` e `#obterUrl`, `MinioArmazenamentoArquivos#enviar` e `#obterUrl`.

## 2. Endpoints

### `POST /bucket` — enviar arquivo

- **Entrada:** `multipart/form-data`, parte `file`. O nome do objeto é o nome original do arquivo e o tipo é o `Content-Type` da parte.
- **Sucesso:** `200`, texto `Arquivo enviado com sucesso!`.
- Aceita qualquer tipo de arquivo. Um objeto com o mesmo nome é substituído, **inclusive uma nota fiscal** (verificado em execução com `notafiscal_pedido_104.pdf`).
- Tamanho: padrão do Spring Boot (1 MB por arquivo). `application.yml` fixa os limites do Tomcat: 10000 parâmetros (cada parte conta), 10 KB de cabeçalho por parte e sem limite próprio de partes.

### `GET /bucket?fileName=...` — obter URL

- **Parâmetro:** `fileName` (obrigatório).
- **Resposta:** status `301`, sem cabeçalho `Location`, com a URL pré-assinada no corpo como texto. A URL vale por 1 hora.
- A existência do objeto não é verificada: para um nome inexistente a rota também responde `301`, e a URL devolvida responde `404`.

## 3. Tratamento de erros

Não há `@ControllerAdvice`. Casos verificados em execução:

| Situação | Status | Corpo |
|---|---|---|
| `POST` sem a parte `file` (multipart com outra parte) | `400` | formato padrão do Spring Boot |
| `POST` sem corpo multipart | `500` | formato padrão do Spring Boot |
| `POST` com arquivo acima de 1 MB | `413` | — |
| `POST` com cabeçalho de parte acima de 10 KB ou mais de 10000 partes | `413` | — |
| `OPTIONS` de preflight (CORS não é configurado) | `403` | `Invalid CORS request` |
| `TRACE` | `405` | vazio |
| Linha da requisição acima do limite do Tomcat (cerca de 8 KB) | `414` | página do Tomcat |
| `POST` com `Content-Type` da parte vazio | `500` | `Erro ao enviar o arquivo: <mensagem da exceção>` |
| `POST` ou `GET` com MinIO inacessível | `500` | texto com a mensagem da exceção |
| `GET` sem `fileName` | `400` | formato padrão do Spring Boot |
| `GET` com `fileName` vazio | `500` | `Erro ao obter URL do arquivo <mensagem da exceção>` |

## 4. Observações

- As respostas `500` tratadas no controller expõem o nome da classe da exceção e a mensagem interna (por exemplo, o endereço do MinIO).
- Quem souber o código de um pedido pode obter a URL da nota pelo `GET`, pois o nome do arquivo é previsível (inferido do formato do nome e da ausência de autenticação).
