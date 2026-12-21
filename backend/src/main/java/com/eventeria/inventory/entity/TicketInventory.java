package com.eventeria.inventory.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "ticket_inventory")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class TicketInventory {

    @Id
    @Column(name = "event_id")
    private UUID eventId;

    @Column(nullable = false)
    private int capacity;

    @Column(nullable = false)
    private int held;

    @Column(nullable = false)
    private int confirmed;

    public static TicketInventory open(UUID eventId, int capacity) {
        TicketInventory inventory = new TicketInventory();
        inventory.eventId = eventId;
        inventory.capacity = capacity;
        return inventory;
    }

    public int available() {
        return capacity - held - confirmed;
    }

    public void hold(int quantity) {
        if (quantity > available()) {
            throw new IllegalStateException("Cannot hold more tickets than are available");
        }
        held += quantity;
    }

    public void release(int quantity) {
        if (quantity > held) {
            throw new IllegalStateException("Cannot release more tickets than are held");
        }
        held -= quantity;
    }

    public void confirm(int quantity) {
        if (quantity > held) {
            throw new IllegalStateException("Cannot confirm more tickets than are held");
        }
        held -= quantity;
        confirmed += quantity;
    }

    public void releaseConfirmed(int quantity) {
        if (quantity > confirmed) {
            throw new IllegalStateException("Cannot release more tickets than are confirmed");
        }
        confirmed -= quantity;
    }
}
