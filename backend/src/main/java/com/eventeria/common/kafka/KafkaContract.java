package com.eventeria.common.kafka;

public final class KafkaContract {

    public static final String BOOKING_EVENTS = "booking-events";
    public static final String BOOKING_EVENTS_DLT = BOOKING_EVENTS + ".DLT";
    public static final String MESSAGE_ID_HEADER = "message-id";
    public static final String EVENT_TYPE_HEADER = "event-type";

    private KafkaContract() {}
}
