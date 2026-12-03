-- Migration V1: create event/trip and ticket_type tables

CREATE TABLE event (
    id BIGSERIAL PRIMARY KEY,
    title VARCHAR(150) NOT NULL,
    description TEXT,
    type VARCHAR(20) NOT NULL,              -- EVENT or TRIP
    origin VARCHAR(150) NOT NULL,
    destination VARCHAR(150),               -- required only when type = 'TRIP'
    event_date TIMESTAMP NOT NULL,
    capacity INTEGER NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE', -- ACTIVE, CANCELLED, or CLOSED
    created_at TIMESTAMP NOT NULL DEFAULT now(),
    updated_at TIMESTAMP NOT NULL DEFAULT now()
);

CREATE TABLE ticket_type (
    id BIGSERIAL PRIMARY KEY,
    event_id BIGINT NOT NULL REFERENCES event(id),
    name VARCHAR(80) NOT NULL,              -- e.g. VIP, Standard, Executive
    price NUMERIC(10, 2) NOT NULL,
    total_quantity INTEGER NOT NULL,
    sold_quantity INTEGER NOT NULL DEFAULT 0
);

CREATE INDEX idx_event_type_status ON event(type, status);
CREATE INDEX idx_ticket_type_event ON ticket_type(event_id);
