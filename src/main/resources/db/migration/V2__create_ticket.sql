-- Migration V2: create ticket table (includes version for optimistic locking)

CREATE TABLE ticket (
    id BIGSERIAL PRIMARY KEY,
    event_id BIGINT NOT NULL REFERENCES event(id),
    ticket_type_id BIGINT NOT NULL REFERENCES ticket_type(id),
    holder_name VARCHAR(150) NOT NULL,
    holder_contact VARCHAR(100),
    unique_code UUID NOT NULL UNIQUE,
    status VARCHAR(12) NOT NULL DEFAULT 'ISSUED', -- ISSUED, VALIDATED, or CANCELLED
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT now(),
    validated_at TIMESTAMP
);

CREATE INDEX idx_ticket_event ON ticket(event_id, status);
