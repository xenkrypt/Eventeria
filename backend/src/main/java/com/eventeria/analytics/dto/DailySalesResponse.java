package com.eventeria.analytics.dto;

import java.time.LocalDate;

public record DailySalesResponse(LocalDate date, long tickets, long grossCents) {}
