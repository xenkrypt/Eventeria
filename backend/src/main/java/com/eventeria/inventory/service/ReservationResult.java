package com.eventeria.inventory.service;

import com.eventeria.inventory.dto.ReservationResponse;

public record ReservationResult(ReservationResponse reservation, boolean created) {}
