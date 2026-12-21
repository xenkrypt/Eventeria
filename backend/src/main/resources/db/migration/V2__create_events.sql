CREATE TABLE events (
    id           UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    organizer_id UUID         NOT NULL REFERENCES users (id),
    title        VARCHAR(200) NOT NULL,
    description  TEXT,
    category     VARCHAR(30)  NOT NULL,
    location     VARCHAR(200) NOT NULL,
    starts_at    TIMESTAMPTZ  NOT NULL,
    poster_url   VARCHAR(500),
    price_cents  INTEGER      NOT NULL CHECK (price_cents >= 0),
    capacity     INTEGER      NOT NULL CHECK (capacity > 0),
    status       VARCHAR(20)  NOT NULL CHECK (status IN ('DRAFT', 'PUBLISHED', 'CANCELLED')),
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at   TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX idx_events_organizer_id ON events (organizer_id);
CREATE INDEX idx_events_category ON events (category);
CREATE INDEX idx_events_location ON events (location);
CREATE INDEX idx_events_starts_at ON events (starts_at);
CREATE INDEX idx_events_status ON events (status);