CREATE TABLE bookings (
    id                UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    reservation_id    UUID        NOT NULL UNIQUE REFERENCES reservations (id),
    event_id          UUID        NOT NULL REFERENCES events (id),
    user_id           UUID        NOT NULL REFERENCES users (id),
    quantity          INTEGER     NOT NULL CHECK (quantity > 0),
    total_cents       BIGINT      NOT NULL CHECK (total_cents >= 0),
    booking_reference VARCHAR(20) NOT NULL UNIQUE,
    status            VARCHAR(20) NOT NULL CHECK (status IN ('CONFIRMED', 'CANCELLED')),
    created_at        TIMESTAMPTZ NOT NULL DEFAULT now(),
    cancelled_at      TIMESTAMPTZ
);

CREATE INDEX idx_bookings_user_id ON bookings (user_id);
CREATE INDEX idx_bookings_event_id ON bookings (event_id);
