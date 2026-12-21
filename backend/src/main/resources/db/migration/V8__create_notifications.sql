CREATE TABLE notifications (
    id         UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id    UUID         NOT NULL REFERENCES users (id),
    booking_id UUID         REFERENCES bookings (id),
    type       VARCHAR(30)  NOT NULL CHECK (type IN ('BOOKING_CONFIRMED', 'BOOKING_CANCELLED')),
    message    VARCHAR(500) NOT NULL,
    read       BOOLEAN      NOT NULL DEFAULT false,
    created_at TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX idx_notifications_user_read_created_at ON notifications (user_id, read, created_at);
