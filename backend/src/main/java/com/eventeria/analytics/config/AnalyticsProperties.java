package com.eventeria.analytics.config;

import jakarta.validation.constraints.NotNull;
import java.time.ZoneId;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/** @param timeZone decides which calendar day a booking counts towards in the daily sales */
@Validated
@ConfigurationProperties("app.analytics")
public record AnalyticsProperties(@NotNull ZoneId timeZone) {}
