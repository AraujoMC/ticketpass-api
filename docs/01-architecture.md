# Architecture & Clean Code Conventions

## Chosen Architecture: Classic Layered Architecture

The codebase uses a **Layered Architecture** under the root package `com.ticketpass`:

```text
src/main/java/com/ticketpass/
├─ TicketpassApiApplication.java   # Application entry point
├─ config/                         # OpenAPI setup & @ConfigurationProperties bindings
├─ controller/                     # HTTP/REST controllers (thin request/response layer)
├─ dto/                            # Immutable Java 21 record DTOs + validation rules
├─ exception/                      # Global @RestControllerAdvice, ErrorResponse, custom exceptions
├─ model/                          # JPA entities and domain enums
├─ repository/                     # Spring Data JPA interfaces & atomic JPQL updates
└─ service/                        # Business logic, JWT signing, QR generation, gate validation
```

### Why Layered Architecture is the Best Fit for This Project

1. **Idiomatic & Zero Friction in Spring Boot:** Every Java/Spring developer immediately knows where controllers, services, repositories, entities, DTOs, and exceptions live.
2. **Right-sized for Scope (No Over-Engineering):** For a ~35–50 class REST API, splitting every domain into 5 nested subfolders would create ~18 folders holding 1–2 files each. Top-level layers keep navigation fast and clean.
3. **Clear Separation of Concerns:**
   - `controller/` handles only HTTP routing, status codes, and input `@Valid` triggers.
   - `service/` enforces business rules and transactional boundaries.
   - `repository/` isolates persistence and atomic SQL/JPQL operations.
   - `exception/` centralizes all error mapping in one place (`GlobalExceptionHandler`).
   - `config/` binds `application.yml` settings into type-safe records (`TicketPassProperties`).
4. **Ready to Scale:** When `ReportService` and `ReportController` arrive in Phase 5, or Redis locking arrives in Phase 4, each addition slots cleanly into the existing layers without structural rework.

## Clean Code Principles Applied

- **Type-safe configuration:** `TicketPassProperties` binds `ticketpass.*` settings via `@ConfigurationProperties` instead of scattering raw `@Value` annotations.
- **Immutable DTOs:** All request and response contracts are Java `record` types with explicit Jakarta Bean Validation annotations.
- **Small, focused methods:** Validation helpers (`validateEventInput`, `requireEditable`, `reject`) prevent duplicated logic and keep nesting shallow.
- **Consistent English naming:** All packages, classes, methods, database tables/columns, API paths, comments, and docs use clear, domain-driven English.

## Standardized Error Format

Every exception handled by `GlobalExceptionHandler` returns the same `ErrorResponse` JSON structure:

```json
{
  "timestamp": "2026-12-03T10:15:30",
  "status": 422,
  "code": "BUSINESS_RULE_VIOLATION",
  "message": "Event is sold out."
}
```
