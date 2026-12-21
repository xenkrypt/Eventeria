CREATE TABLE event_stats (
    event_id      UUID        PRIMARY KEY REFERENCES events (id),
    tickets_sold  BIGINT      NOT NULL DEFAULT 0 CHECK (tickets_sold >= 0),
    gross_cents   BIGINT      NOT NULL DEFAULT 0 CHECK (gross_cents >= 0),
    confirmations INTEGER     NOT NULL DEFAULT 0 CHECK (confirmations >= 0),
    cancellations INTEGER     NOT NULL DEFAULT 0 CHECK (cancellations >= 0),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT now()
);
