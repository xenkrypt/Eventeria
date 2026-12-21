package com.eventeria.common.kafka;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("app.kafka")
public record KafkaAppProperties(
        @Min(1) int partitions, @NotNull Duration retryInterval, @Min(0) int maxRetries) {}
