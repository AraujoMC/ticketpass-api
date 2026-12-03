-- Migration V3: create validation_history audit table (records both successes and failures)

CREATE TABLE validation_history (
    id BIGSERIAL PRIMARY KEY,
    ticket_id BIGINT REFERENCES ticket(id), -- nullable when token is invalid or ticket does not exist
    event_id BIGINT REFERENCES event(id),   -- nullable when the event cannot be identified
    result VARCHAR(30) NOT NULL,            -- SUCCESS, INVALID, NOT_FOUND, ALREADY_USED, CANCELLED, EVENT_INACTIVE, OUTSIDE_WINDOW
    reason VARCHAR(255),
    validator VARCHAR(100) NOT NULL,        -- gate or scanner identifier (e.g. gate-1)
    validated_at TIMESTAMP NOT NULL DEFAULT now()
);

CREATE INDEX idx_validation_event_date ON validation_history(event_id, validated_at);
