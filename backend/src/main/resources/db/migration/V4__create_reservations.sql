CREATE TABLE reservations (
    id              UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    event_id        UUID         NOT NULL REFERENCES events (id),
    user_id         UUID         NOT NULL REFERENCES users (id),
    quantity        INTEGER      NOT NULL CHECK (quantity > 0),
    status          VARCHAR(20)  NOT NULL CHECK (status IN ('HELD', 'CONFIRMED', 'EXPIRED', 'CANCELLED')),
    expires_at      TIMESTAMPTZ  NOT NULL,
    idempotency_key VARCHAR(100) NOT NULL,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT uq_reservations_user_idempotency_key UNIQUE (user_id, idempotency_key)
);

CREATE INDEX idx_reservations_status_expires_at ON reservations (status, expires_at);
