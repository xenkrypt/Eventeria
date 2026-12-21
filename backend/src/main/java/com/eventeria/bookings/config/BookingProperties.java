package com.eventeria.bookings.config;

import jakarta.validation.constraints.Min;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("app.bookings")
public record BookingProperties(@Min(0) int cancellationCutoffHours) {}
