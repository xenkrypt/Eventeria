package com.eventeria.events.dto;

import com.eventeria.events.entity.EventCategory;
import java.time.LocalDate;

public record EventSearchParams(String q, EventCategory category, String location, LocalDate from, LocalDate to) {}
