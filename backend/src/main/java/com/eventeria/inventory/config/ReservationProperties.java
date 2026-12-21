package com.eventeria.inventory.config;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("app.reservations")
public record ReservationProperties(
        @NotNull Duration holdDuration, @Min(1) int maxPerReservation, @NotNull Duration expiryInterval) {}
