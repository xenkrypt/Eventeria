-- Net figures per day: a cancellation subtracts on the day it happens, so a single day can be negative.
CREATE TABLE daily_sales (
    event_id    UUID   NOT NULL REFERENCES events (id),
    sale_date   DATE   NOT NULL,
    tickets     BIGINT NOT NULL DEFAULT 0,
    gross_cents BIGINT NOT NULL DEFAULT 0,
    PRIMARY KEY (event_id, sale_date)
);
