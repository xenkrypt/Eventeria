package com.eventeria.analytics.repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class SalesStatsRepository {

    private final JdbcClient jdbc;

    public record EventStatsRow(
            UUID eventId, long ticketsSold, long grossCents, int confirmations, int cancellations, Instant updatedAt) {}

    public record DailySalesRow(LocalDate saleDate, long tickets, long grossCents) {}

    /**
     * Increments in SQL, so concurrent messages for one event can never overwrite each other. PostgreSQL checks the
     * CHECK constraints on the proposed row before it resolves the conflict, so the insert side is clamped at zero
     * (only reachable when the confirmation was never seen) and the update side applies the real delta.
     */
    public void addToEventStats(
            UUID eventId, long tickets, long grossCents, int confirmations, int cancellations, Instant at) {
        jdbc.sql("""
                        INSERT INTO event_stats (event_id, tickets_sold, gross_cents, confirmations, cancellations, updated_at)
                        VALUES (:eventId, GREATEST(:tickets, 0), GREATEST(:gross, 0), :confirmations, :cancellations, :at)
                        ON CONFLICT (event_id) DO UPDATE SET
                            tickets_sold = event_stats.tickets_sold + :tickets,
                            gross_cents = event_stats.gross_cents + :gross,
                            confirmations = event_stats.confirmations + :confirmations,
                            cancellations = event_stats.cancellations + :cancellations,
                            updated_at = :at
                        """)
                .param("eventId", eventId)
                .param("tickets", tickets)
                .param("gross", grossCents)
                .param("confirmations", confirmations)
                .param("cancellations", cancellations)
                .param("at", Timestamp.from(at))
                .update();
    }

    public void addToDailySales(UUID eventId, LocalDate saleDate, long tickets, long grossCents) {
        jdbc.sql("""
                        INSERT INTO daily_sales (event_id, sale_date, tickets, gross_cents)
                        VALUES (:eventId, :saleDate, :tickets, :gross)
                        ON CONFLICT (event_id, sale_date) DO UPDATE SET
                            tickets = daily_sales.tickets + EXCLUDED.tickets,
                            gross_cents = daily_sales.gross_cents + EXCLUDED.gross_cents
                        """)
                .param("eventId", eventId)
                .param("saleDate", saleDate)
                .param("tickets", tickets)
                .param("gross", grossCents)
                .update();
    }

    public List<EventStatsRow> findEventStats(Collection<UUID> eventIds) {
        if (eventIds.isEmpty()) {
            return List.of();
        }
        return jdbc.sql("""
                        SELECT event_id, tickets_sold, gross_cents, confirmations, cancellations, updated_at
                        FROM event_stats WHERE event_id IN (:eventIds)
                        """)
                .param("eventIds", eventIds)
                .query((rs, rowNum) -> new EventStatsRow(
                        rs.getObject("event_id", UUID.class),
                        rs.getLong("tickets_sold"),
                        rs.getLong("gross_cents"),
                        rs.getInt("confirmations"),
                        rs.getInt("cancellations"),
                        rs.getTimestamp("updated_at").toInstant()))
                .list();
    }

    public List<DailySalesRow> findDailySales(UUID eventId, LocalDate from, LocalDate to) {
        return jdbc.sql("""
                        SELECT sale_date, tickets, gross_cents FROM daily_sales
                        WHERE event_id = :eventId AND sale_date BETWEEN :from AND :to
                        ORDER BY sale_date
                        """)
                .param("eventId", eventId)
                .param("from", from)
                .param("to", to)
                .query((rs, rowNum) ->
                        new DailySalesRow(rs.getObject("sale_date", LocalDate.class), rs.getLong("tickets"), rs.getLong("gross_cents")))
                .list();
    }
}
