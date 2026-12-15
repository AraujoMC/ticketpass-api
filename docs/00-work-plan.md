# Complete Work Plan: TicketPass API

Each task indicates its **owner**: 🅰️ Araújo, 🅻 Lesliana, 🆅 Vassa, 👥 Everyone.

> **Current repository status:** **Phases 0, 1, 2, 3 (MVP), and 4 (Redis & Concurrency) are complete and tested.** **Phases 5 and 6** are documented below as upcoming milestones.

---

## What the System Delivers at Phase 3 (MVP)

By completing **Phase 3**, the API provides a complete end-to-end digital ticketing workflow:

1. **Event & Trip Management (`/api/events`):** Create, list (paginated with `type` and `status` filters), inspect, update, cancel, and configure ticket tiers (`VIP`, `Standard`, etc.) while enforcing destination requirements for `TRIP`, future event dates, edit locks on cancelled/closed events, and capacity limits across tiers.
2. **Ticket Issuance & Cancellation (`/api/tickets`):** Issue tickets only for active events with open capacity and tier stock, generate a unique `UUID` (`unique_code`), query ticket details, and cancel unused tickets (returning capacity back to stock).
3. **Signed JWT & QR Code (`/api/tickets/{id}/qrcode` & `/full`):** Sign `HS256` JWTs (`sub`, `evt`, `jti`, `exp`) using configuration secrets and export 300×300 PNG QR Codes (error correction level `M`) or Base64-encoded JSON payloads.
4. **Gate Validation & Audit Trail (`/api/validations`):** Verify JWT signature/expiration, match ticket and `jti`, check active event status and validation window (`-2h` to `+6h`), reject cancelled tickets, atomically transition `ISSUED -> VALIDATED` (`UPDATE ... WHERE id = :id AND status = 'ISSUED'`) to prevent double entry, and persist **every** attempt (success and failure) in `validation_history`.

---

## Phase 0: Setup ✅

| # | Step | Owner |
|---|---|---|
| 0.1 | Install JDK 21, Maven, Docker, Git, and IDE | 👥 |
| 0.2 | Initialize Spring Boot project: Web, Data JPA, Validation, PostgreSQL, Data Redis, Lombok, Flyway | 🅰️ |
| 0.3 | Add to `pom.xml`: `springdoc-openapi-starter-webmvc-ui`, `zxing core` + `javase`, `jjwt` | 🅻 |
| 0.4 | Create `docker-compose.yml` with PostgreSQL 16 and Redis 7 | 🆅 |
| 0.5 | Configure `application.yml` (datasource, Redis, Flyway, environment-driven `ticketpass.token.secret`) | 🆅 |
| 0.6 | Structure clean application packages (`config`, `controller`, `dto`, `exception`, `model`, `repository`, `service`) | 👥 |
| 0.7 | Protect `main` on GitHub and establish `feature/...` → Pull Request → peer review | 👥 |
| 0.8 | Write `CONTRIBUTING.md` (branch naming, commit format) | 🅰️ |

---

## Phase 1: Core System ✅

### Events & Ticket Tiers (🅰️)

1. Migration `V1__create_event.sql` (`event` and `ticket_type` tables).
2. Entities `Event` and `TicketType`, enums `EventType` and `EventStatus`.
3. `EventRepository` with pagination and optional filters.
4. Record DTOs: `EventRequest`, `EventResponse`, `TicketTypeRequest`, `TicketTypeResponse`.
5. `EventService` enforcing: `TRIP` requires destination, future date, ticket type totals within capacity, no edits to cancelled/closed events.
6. `EventController`: `POST`, `GET` (list & detail), `PUT`, `PATCH /cancel`, and `/ticket-types`.
7. Tests: JUnit/Mockito unit tests in `EventServiceTest` and `MockMvc` tests in `EventControllerTest`.

### Simple Tickets (🅻)

1. Migration `V2__create_ticket.sql` with `unique_code` (UUID) and `version` (`@Version`).
2. Entity `Ticket`, enum `TicketStatus { ISSUED, VALIDATED, CANCELLED }`, `TicketRepository`, and DTOs.
3. `TicketService.issue()`: active event, available spots, tier ownership, tier stock, `UUID.randomUUID()`.
4. `TicketController`: `POST /api/tickets`, `GET /api/tickets/{id}`, `PATCH /api/tickets/{id}/cancel`.
5. Tests: successful issuance, sold-out event, cancelled event, and double cancellation.

### Audit History & Cross-Cutting Error Handling (🆅 + 🅰️)

1. Migration `V3__create_validation_history.sql`.
2. Entity `ValidationHistory`, enum `ValidationResult`, `ValidationHistoryRepository`, and `HistoryService.record(...)`.
3. Centralized `GlobalExceptionHandler` (`@RestControllerAdvice`) in `exception/` with standardized `ErrorResponse`, `BusinessRuleException`, and `ResourceNotFoundException`.

---

## Phase 2: JWT Token & QR Code ✅ (🅻)

1. `TokenService` using JWT (`HS256`): claims `sub`, `evt`, `jti`, `exp`, secret read from configuration.
2. Automatic JWT generation upon ticket issuance.
3. `QrCodeService` using ZXing (`300×300` px, level `M`).
4. Endpoints `GET /api/tickets/{id}/qrcode` (`image/png`) and `GET /api/tickets/{id}/full` (data + Base64 QR).
5. Tests: valid token verification, tampered token rejection, expired token rejection, and ZXing `MultiFormatReader` round-trip decoding.

---

## Phase 3: Full Gate Validation — MVP ✅ (🅰️ + 🆅 + 👥)

1. `EventService.isWithinValidationWindow(Event, LocalDateTime)` (`-2h` to `+6h`, configurable) and `isActive(Long)`.
2. Endpoint `POST /api/validations` and `ValidationService.validate()` in strict order:
   1. `TokenService.verify` → `INVALID`
   2. Ticket lookup & `jti` match → `NOT_FOUND`
   3. Active event & time window → `EVENT_INACTIVE` / `OUTSIDE_WINDOW`
   4. `CANCELLED` status check → `CANCELLED`
   5. Atomic `UPDATE ticket SET status='VALIDATED', validated_at=:now WHERE id=:id AND status='ISSUED'` → 0 rows: `ALREADY_USED`
   6. Always persist audit entry in `HistoryService`
3. Clear gate response (`valid`, `result`, `message`, `holder`, `ticketType`).
4. Unit tests in `ValidationServiceTest` and full E2E integration test in `MvpFlowIntegrationTest`.

---

## Phase 4: Redis & Concurrency ✅ (🆅, supported by 🅻 & 🅰️)

1. Configure `StringRedisTemplate`.
2. Per-ticket distributed lock: `SET ticket:lock:{jti} 1 NX EX 10` before validating, released in `finally` (`VALIDATION_IN_PROGRESS` on contention).
3. Used-ticket cache: `SET ticket:used:{jti}` after successful validation to fast-reject `ALREADY_USED` without hitting PostgreSQL.
4. Optional per-validator rate limiting (`INCR` + `EXPIRE`).
5. Evict/mark Redis cache when cancelling a ticket.
6. `@Cacheable("events")` on `EventService.getOrThrow`, with `@CacheEvict` on update/cancel.
7. Concurrency test: `ExecutorService` with 50 threads validating the same ticket simultaneously using Testcontainers (PostgreSQL + Redis), ensuring only **one** succeeds.

---

## Phase 5: Reporting & Extras ⬜

### Reporting (🅰️)

1. `GET /api/events/{id}/report`: issued, validated, cancelled, unused, attendance rate (safe against division by zero).
2. Aggregate query using `COUNT(*) FILTER (WHERE ...)`.
3. Suspicious attempts breakdown from `validation_history` grouped by `result`.
4. `GET /api/events/{id}/validations`: paginated history with `result`, `from`, `to` filters.
5. Per-tier revenue breakdown (`SUM(price)`).
6. Optional CSV export: `GET /api/events/{id}/report/export`.
7. Testcontainers integration tests with deterministic fixture data.

### Security (🆅 leads, 👥 applies)

1. Spring Security with JWT user authentication.
2. Roles: `ADMIN` (full access + reports + events), `ISSUER` (issue/cancel tickets, view events), `VALIDATOR` (`POST /api/validations` + view events).
3. Method-level protection with `@PreAuthorize`.
4. Authorization tests (`401` unauthenticated, `403` wrong role).

### Extras (🅻)

- Ticket delivery (email or shareable link) with QR Code.
- Ticket resend / reissue, invalidating previous tokens if needed.

---

## Phase 6: Wrap-up ⬜

| # | Step | Owner |
|---|---|---|
| 6.1 | 70%+ service test coverage (JaCoCo Maven plugin) | 👥 |
| 6.2 | Complete Swagger annotations (`@Operation`, `@ApiResponse`, JSON examples) | 👥 |
| 6.3 | Multi-stage `Dockerfile` and `api` service in `docker-compose.yml` | 🆅 |
| 6.4 | Security audit (no secrets in git, clean logs, `.gitignore`, `.env.example`) | 🆅 |
| 6.5 | Data model diagrams and CRC cards | 👥 |
| 6.6 | Finalize project documentation in `docs/` | 👥 |
| 6.7 | Update `README.md` with final status and run instructions | 🅰️ |
| 6.8 | End-to-end demo rehearsal | 👥 |

---

## Dependency Graph

```text
Araújo: Event ──────────────┐
                            ▼
Lesliana:        Ticket → Token/QR ─┐
                                    ▼
Vassa:   History ──────────→ Validation → Redis
                                    │
Araújo:                             └──→ Reports
```

## Team Rules

- 10-minute daily standup.
- No PR merged without tests and peer review.
- Never edit merged Flyway migrations (always create a new `V__`).
- Small, frequent PRs (one feature per PR).
- Communicate any contract change (field, enum, endpoint) the same day.
