package com.eventeria.inventory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.eventeria.inventory.entity.TicketInventory;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class TicketInventoryTest {

    private final TicketInventory inventory = TicketInventory.open(UUID.randomUUID(), 10);

    @Test
    void newInventoryIsFullyAvailable() {
        assertThat(inventory.available()).isEqualTo(10);
        assertThat(inventory.getHeld()).isZero();
    }

    @Test
    void holdingAndReleasingMovesAvailability() {
        inventory.hold(4);
        assertThat(inventory.available()).isEqualTo(6);

        inventory.release(3);
        assertThat(inventory.getHeld()).isEqualTo(1);
        assertThat(inventory.available()).isEqualTo(9);
    }

    @Test
    void cannotHoldMoreThanAvailable() {
        inventory.hold(8);

        assertThatThrownBy(() -> inventory.hold(3)).isInstanceOf(IllegalStateException.class);
        assertThat(inventory.getHeld()).isEqualTo(8);
    }

    @Test
    void cannotReleaseMoreThanHeld() {
        inventory.hold(2);

        assertThatThrownBy(() -> inventory.release(3)).isInstanceOf(IllegalStateException.class);
        assertThat(inventory.getHeld()).isEqualTo(2);
    }

    @Test
    void confirmingMovesTicketsFromHeldToConfirmed() {
        inventory.hold(4);

        inventory.confirm(3);

        assertThat(inventory.getHeld()).isEqualTo(1);
        assertThat(inventory.getConfirmed()).isEqualTo(3);
        assertThat(inventory.available()).isEqualTo(6);
    }

    @Test
    void cannotConfirmMoreThanHeld() {
        inventory.hold(2);

        assertThatThrownBy(() -> inventory.confirm(3)).isInstanceOf(IllegalStateException.class);
        assertThat(inventory.getConfirmed()).isZero();
    }

    @Test
    void releasingConfirmedTicketsMakesThemAvailableAgain() {
        inventory.hold(5);
        inventory.confirm(5);

        inventory.releaseConfirmed(2);

        assertThat(inventory.getConfirmed()).isEqualTo(3);
        assertThat(inventory.available()).isEqualTo(7);
        assertThatThrownBy(() -> inventory.releaseConfirmed(4)).isInstanceOf(IllegalStateException.class);
    }
}
