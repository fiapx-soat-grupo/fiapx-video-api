# fiapx-video-api

API do sistema de processamento de vídeos da **FIAP X** (Hackathon SOAT, Fase 5).

## Versão atual: v0, equivalente ao projeto base

Esta primeira versão reproduz em Java o projeto base em Go apresentado aos investidores, com as mesmas rotas e o mesmo comportamento:

| Rota | O que faz |
|---|---|
| `GET /` | Página de upload (a mesma do projeto base) |
| `POST /upload` | Recebe o vídeo (campo `video`), extrai **1 imagem por segundo** com o ffmpeg e gera um `.zip` |
| `GET /download/{arquivo}` | Baixa o zip gerado |
| `GET /api/status` | Lista os zips disponíveis |

Além disso: Swagger em `/swagger-ui.html` e health check em `/actuator/health`.

Como no projeto base, o vídeo é processado **dentro da requisição** e os arquivos ficam no disco local (`uploads/`, `outputs/`, `temp/`). Esses são justamente os pontos que as próximas versões resolvem:

| Limitação da v0 (herdada do projeto base) | Próxima etapa |
|---|---|
| Processa dentro da requisição HTTP | Upload responde `202 Accepted` e o vídeo vai para uma fila |
| Sem fila: em pico, requisições se perdem | RabbitMQ com ack manual e DLQ |
| Processa um vídeo por vez | Vários workers no `fiapx-video-processor` |
| Disco local | S3 (MinIO no ambiente local) |
| Sem banco | PostgreSQL com o status de cada vídeo |
| Sem login | Usuário e senha, com JWT |
| Nome do zip pelo horário em segundos | ID único por vídeo |
| Sem aviso de erro | Notificação por e-mail (`fiapx-notification`) |

## Como rodar

### Com Docker (inclui o ffmpeg)

```bash
docker build -t fiapx-video-api .
docker run -p 8080:8080 fiapx-video-api
```

### Com Maven

Requer **Java 21** e o **ffmpeg** no PATH (no Windows: `winget install Gyan.FFmpeg`).

```bash
mvn spring-boot:run
```

Acesse http://localhost:8080 e envie um vídeo.

## Testes

```bash
mvn verify
```

O relatório de cobertura fica em `target/site/jacoco/index.html`. Os testes que chamam o ffmpeg de verdade são pulados se ele não estiver instalado; no CI ele é instalado antes do build.

## Estrutura

```
br.com.fiapx.videoapi
├── web            VideoController (rotas)
├── service        ProcessamentoVideoService (salva, processa, lista, localiza)
├── processamento  ExtratorDeFrames (ffmpeg), CompactadorZip, ValidadorDeVideo
├── dto            Respostas JSON (mesmos campos do projeto base)
└── config         Pastas e parâmetros do ffmpeg (application.yml)
```

As classes de `processamento` não dependem do Spring: elas serão movidas para o `fiapx-video-processor` quando o processamento sair da API.
