CREATE TABLE ticket_inventory (
    event_id  UUID    PRIMARY KEY REFERENCES events (id),
    capacity  INTEGER NOT NULL,
    held      INTEGER NOT NULL DEFAULT 0,
    confirmed INTEGER NOT NULL DEFAULT 0,
    CONSTRAINT ck_ticket_inventory_balance
        CHECK (held >= 0 AND confirmed >= 0 AND held + confirmed <= capacity)
);

INSERT INTO ticket_inventory (event_id, capacity, held, confirmed)
SELECT id, capacity, 0, 0
FROM events
WHERE status = 'PUBLISHED';
