# Contributing Guide (TicketPass API)

## Branching Workflow

| Branch | Owner | Purpose |
|---|---|---|
| `main` | Everyone | Stable, tested code only. Never commit directly to `main`. |
| `feature/<module>-<task>` | Any member | Feature branches (e.g., `feature/event-crud`, `feature/validation-flow`). |

## Daily Git Workflow

```bash
# 1. Sync main before starting work
git checkout main
git pull

# 2. Create a short-lived feature branch
git checkout -b feature/event-crud

# 3. Implement, run tests, and commit small changes
./mvnw test
git add .
git commit -m "Event: enforce destination requirement for trips"
git push -u origin feature/event-crud
```

## Pull Requests and Cross-Review

1. Open a **Pull Request** from `feature/...` into `main`.
2. Ensure the full test suite passes (`./mvnw test`).
3. At least **one other teammate** must review and approve before merging.

## Commit Message Format

Keep messages short, in the imperative present tense, prefixed by the module:

- `Event: validate future date on creation`
- `Ticket: implement issuance with tier stock validation`
- `Token: sign HS256 JWT and generate PNG QR Code`
- `Validation: record all gate attempts in audit history`

## Ground Rules

- Never commit passwords, JWT secrets, or `.env` files.
- Never modify a Flyway migration already merged into `main` (always add a new `V__` migration).
- If a shared contract (DTO, enum, endpoint) changes, notify the team the same day.
