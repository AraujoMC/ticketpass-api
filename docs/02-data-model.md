# Data Model & Flyway Migrations

Database schema changes are managed exclusively by Flyway under `src/main/resources/db/migration/`. Hibernate runs with `ddl-auto: validate` to verify entity mappings match the migrations.

## Entity-Relationship Diagram

```mermaid
erDiagram
    EVENT ||--o{ TICKET_TYPE : defines
    EVENT ||--o{ TICKET : issues
    TICKET_TYPE ||--o{ TICKET : classifies
    TICKET ||--o{ VALIDATION_HISTORY : logs
    EVENT ||--o{ VALIDATION_HISTORY : audits

    EVENT {
        bigint id PK
        varchar title
        text description
        varchar type
        varchar origin
        varchar destination
        timestamp event_date
        int capacity
        varchar status
    }

    TICKET_TYPE {
        bigint id PK
        bigint event_id FK
        varchar name
        numeric price
        int total_quantity
        int sold_quantity
    }

    TICKET {
        bigint id PK
        bigint event_id FK
        bigint ticket_type_id FK
        varchar holder_name
        varchar holder_contact
        uuid unique_code UK
        varchar status
        bigint version
        timestamp created_at
        timestamp validated_at
    }

    VALIDATION_HISTORY {
        bigint id PK
        bigint ticket_id FK
        bigint event_id FK
        varchar result
        varchar reason
        varchar validator
        timestamp validated_at
    }
```

## Applied Migrations

1. **`V1__create_event.sql`**
   - Creates `event` (`type`: `EVENT` or `TRIP`; `status`: `ACTIVE`, `CANCELLED`, or `CLOSED`).
   - Creates `ticket_type` linked to `event` with `total_quantity` and `sold_quantity` tracking.
2. **`V2__create_ticket.sql`**
   - Creates `ticket` with `unique_code` (`UUID` embedded as JWT `jti`), `status` (`ISSUED`, `VALIDATED`, `CANCELLED`), `version` (`@Version`), and composite index `(event_id, status)`.
3. **`V3__create_validation_history.sql`**
   - Creates `validation_history` with nullable `ticket_id` and `event_id` so invalid or unknown tokens are still audited.

## Ticket State Transitions

```mermaid
stateDiagram-v2
    [*] --> ISSUED : POST /api/tickets
    ISSUED --> VALIDATED : POST /api/validations (atomic UPDATE)
    ISSUED --> CANCELLED : PATCH /api/tickets/{id}/cancel
```
