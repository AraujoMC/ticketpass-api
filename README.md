# 🎫 TicketPass API

API REST para **emissão, gestão e validação de bilhetes digitais** (eventos e viagens),
com tokens JWT assinados e QR Code, para reduzir fraudes e impedir a reutilização de bilhetes.

## Equipa

| Nome | Módulo principal |
|---|---|
| Araújo | Eventos/Viagens e Relatórios |
| Lesliana | Emissão de bilhetes, Token e QR Code |
| Vassa | Validação, Redis e Histórico |

## Tecnologias

Java 21 · Spring Boot 3.2.5 · PostgreSQL 16 · Redis 7 · Flyway · Swagger/OpenAPI · JJWT · ZXing · JUnit 5

## Como correr (em desenvolvimento)

1. Instalar JDK 21, Docker e Git
2. (Opcional) Copiar `.env.example` para `.env` e ajustar `TICKETPASS_TOKEN_SECRET`
3. Subir PostgreSQL e Redis:
   ```bash
   docker compose up -d
   ```
4. Arrancar a API:
   ```bash
   ./mvnw spring-boot:run
   ```
5. Abrir o Swagger UI em `http://localhost:8080/swagger-ui.html`

## Correr os testes automatizados

Os testes usam H2 em modo PostgreSQL + Flyway, pelo que funcionam sem precisar do Docker ligado:

```bash
./mvnw test
```

## Estrutura do repositório

```text
ticketpass-api/
├─ docs/                             Documentação do projecto (Fases 0 a 3 + plano)
│  ├─ 00-plano-de-trabalho.md
│  ├─ 01-arquitectura-e-pacotes.md
│  ├─ 02-modelo-de-dados.md
│  └─ 03-api-e-fluxo-mvp.md
├─ src/main/java/com/ticketpass/
│  ├─ comum/                         Erros padronizados e exceções base
│  ├─ evento/                        Eventos, viagens e tipos de bilhete
│  ├─ bilhete/                       Emissão, cancelamento, JWT e QR Code
│  ├─ validacao/                     Validação na porta e histórico
│  └─ relatorio/                     Reservado para a Fase 5
├─ src/main/resources/
│  ├─ application.yml                Configuração da API
│  └─ db/migration/                  Migrações Flyway (V1 a V3)
├─ docker-compose.yml                PostgreSQL 16 + Redis 7
├─ .env.example                      Variáveis de ambiente de exemplo
├─ CONTRIBUINDO.md                   Fluxo Git e regras de equipa
└─ README.md
```

## Estado do projecto

| Fase | Descrição | Estado |
|---|---|---|
| 0 | Preparação (projecto, Docker, Flyway, Swagger, pacotes) | ✅ Concluída |
| 1 | Base do sistema (eventos, bilhetes simples, histórico, erros) | ✅ Concluída |
| 2 | Token JWT (HS256) e QR Code (ZXing PNG / Base64) | ✅ Concluída |
| 3 | Validação completa (**MVP** ponta a ponta) | ✅ Concluída |
| 4 | Redis (lock e cache de concorrência) | ⬜ Por fazer |
| 5 | Relatórios e segurança | ⬜ Por fazer |
| 6 | Fecho | ⬜ Por fazer |

## Documentação

Ver a pasta [`docs/`](docs/).
