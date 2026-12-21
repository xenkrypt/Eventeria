package com.eventeria.events.dto;

import com.eventeria.events.entity.EventCategory;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.time.Instant;

public record EventRequest(
        @NotBlank @Size(max = 200) String title,
        @Size(max = 5000) String description,
        @NotNull EventCategory category,
        @NotBlank @Size(max = 200) String location,
        @NotNull @Future Instant startsAt,
        @Size(max = 500) String posterUrl,
        @NotNull @PositiveOrZero Integer priceCents,
        @NotNull @Positive Integer capacity) {}
