# 🎫 TicketPass API

REST API for **issuing, managing, and validating digital tickets** (events and trips) using signed JWT tokens and QR Codes to prevent fraud and ticket reuse.

## Team

| Member | Primary Responsibility |
|---|---|
| Araújo | Events / Trips and Reporting |
| Lesliana | Ticket Issuance, JWT Token, and QR Code |
| Vassa | Gate Validation, Redis, and Audit History |

## Tech Stack

Java 21 · Spring Boot 3.2.5 · PostgreSQL 16 · Redis 7 · Flyway · Swagger / OpenAPI · JJWT · ZXing · JUnit 5

## Getting Started (Local Development)

1. Install JDK 21, Docker, and Git.
2. (Optional) Copy `.env.example` to `.env` and adjust `TICKETPASS_TOKEN_SECRET`.
3. Start PostgreSQL and Redis:
   ```bash
   docker compose up -d
   ```
4. Run the API:
   ```bash
   ./mvnw spring-boot:run
   ```
5. Open Swagger UI at `http://localhost:8080/swagger-ui.html`.

## Running Automated Tests

Tests run against an in-memory H2 database in PostgreSQL compatibility mode with Flyway enabled, so no Docker daemon is required:

```bash
./mvnw test
```

## Architecture & Project Structure

The project follows a **Layered Architecture** (`config`, `controller`, `dto`, `exception`, `model`, `repository`, `service`) with Clean Code conventions throughout:

```text
ticketpass-api/
├─ docs/                             Project documentation (Phases 0-6 plan, architecture, DB, API)
│  ├─ 00-work-plan.md
│  ├─ 01-architecture.md
│  ├─ 02-data-model.md
│  └─ 03-api-and-mvp-flow.md
├─ src/main/java/com/ticketpass/
│  ├─ TicketpassApiApplication.java  Spring Boot entry point
│  ├─ config/                        OpenAPI metadata and type-safe properties
│  ├─ controller/                    REST endpoints (/api/events, /api/tickets, /api/validations)
│  ├─ dto/                           Immutable Java 21 record DTOs with Bean Validation
│  ├─ exception/                     Centralized @RestControllerAdvice and domain exceptions
│  ├─ model/                         JPA entities and domain enums
│  ├─ repository/                    Spring Data JPA repositories
│  └─ service/                       Business logic, JWT tokens, QR Codes, gate validation, history
├─ src/main/resources/
│  ├─ application.yml                Application configuration
│  └─ db/migration/                  Flyway SQL migrations (V1 to V3)
├─ docker-compose.yml                PostgreSQL 16 + Redis 7
├─ .env.example                      Sample environment variables
├─ CONTRIBUTING.md                   Branching workflow and commit conventions
└─ README.md
```

## Project Status

| Phase | Description | Status |
|---|---|---|
| 0 | Setup (Spring Boot, Docker, Flyway, Swagger, packages) | ✅ Done |
| 1 | Core System (events, tickets, validation history, error handling) | ✅ Done |
| 2 | JWT Token (HS256) and QR Code (ZXing PNG / Base64) | ✅ Done |
| 3 | Full Gate Validation (**MVP** end-to-end) | ✅ Done |
| 4 | Redis (distributed lock and used-ticket cache) | ✅ Complete |
| 5 | Reporting and Spring Security | ⬜ Pending |
| 6 | Wrap-up (JaCoCo, Dockerfile, final review) | ⬜ Pending |

## Documentation

See [`docs/`](docs/).
