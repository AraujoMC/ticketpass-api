# API Reference & MVP Flow (Phases 1-3)

When the application is running locally, interactive OpenAPI documentation is available at `http://localhost:8080/swagger-ui.html`.

---

## 1. Events (`/api/events`)

| Method | Path | Description |
|---|---|---|
| `POST` | `/api/events` | Create an event or trip (`TRIP` requires `destination`; `eventDate` must be in the future) |
| `GET` | `/api/events` | Paginated list with optional filters (`?type=EVENT&status=ACTIVE&page=0&size=20`) |
| `GET` | `/api/events/{id}` | Retrieve event details and remaining spots |
| `PUT` | `/api/events/{id}` | Update an active event (blocked if `CANCELLED` or `CLOSED`) |
| `PATCH` | `/api/events/{id}/cancel` | Cancel an active event |
| `POST` | `/api/events/{id}/ticket-types` | Add a ticket tier without exceeding event capacity |
| `GET` | `/api/events/{id}/ticket-types` | List ticket tiers and live inventory |

### Example: Create an Event and Ticket Tier

```json
POST /api/events
{
  "title": "TicketPass Festival",
  "description": "Opening night",
  "type": "EVENT",
  "origin": "Luanda",
  "destination": null,
  "eventDate": "2026-12-20T20:00:00",
  "capacity": 200
}
```

```json
POST /api/events/1/ticket-types
{
  "name": "VIP",
  "price": 5000.00,
  "totalQuantity": 50
}
```

---

## 2. Tickets, JWT & QR Code (`/api/tickets`)

| Method | Path | Description |
|---|---|---|
| `POST` | `/api/tickets` | Issue a ticket, generate `uniqueCode`, and return signed `HS256` JWT |
| `GET` | `/api/tickets/{id}` | Retrieve ticket details and token |
| `GET` | `/api/tickets/{id}/qrcode` | Download a `300x300` PNG QR Code encoding the JWT |
| `GET` | `/api/tickets/{id}/full` | Retrieve ticket details plus Base64-encoded QR Code |
| `PATCH` | `/api/tickets/{id}/cancel` | Cancel an `ISSUED` ticket and release its spot back to stock |

### JWT Claims (`TokenService`)

- `sub`: ticket ID (`ticket.id`)
- `evt`: event ID (`event.id`)
- `jti`: ticket unique UUID (`ticket.uniqueCode`)
- `exp`: `event.eventDate + expirationMarginHours` (default 6h)

---

## 3. Gate Validation (`/api/validations`)

| Method | Path | Description |
|---|---|---|
| `POST` | `/api/validations` | Validate a scanned QR Code JWT and record the attempt in history |

### Verification Order (`ValidationService`)

1. Verify JWT signature and expiration → `INVALID`
2. Look up ticket and verify `jti == uniqueCode` → `NOT_FOUND`
3. Verify event is `ACTIVE` and within the validation window (`-2h` to `+6h`) → `EVENT_INACTIVE` / `OUTSIDE_WINDOW`
4. Reject if ticket status is `CANCELLED` → `CANCELLED`
5. Atomically update `ISSUED -> VALIDATED` (`WHERE id = :id AND status = 'ISSUED'`) → `ALREADY_USED` if 0 rows affected
6. Record `SUCCESS` in `validation_history` and return gate approval

### Request & Response Examples

```json
POST /api/validations
{
  "token": "eyJhbGciOiJIUzI1NiJ9...",
  "validator": "gate-1"
}
```

Accepted response:

```json
{
  "valid": true,
  "result": "SUCCESS",
  "message": "Ticket is valid.",
  "holder": "Carlos Mendes",
  "ticketType": "VIP"
}
```

Second scan response:

```json
{
  "valid": false,
  "result": "ALREADY_USED",
  "message": "This ticket has already been used.",
  "holder": null,
  "ticketType": null
}
```
