package com.eventeria.bookings.service;

import com.eventeria.bookings.dto.BookingResponse;

public record BookingResult(BookingResponse booking, boolean created) {}
