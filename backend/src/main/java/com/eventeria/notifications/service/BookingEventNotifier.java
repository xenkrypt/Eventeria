package com.eventeria.notifications.service;

import com.eventeria.auth.repository.UserRepository;
import com.eventeria.bookings.event.BookingEventMessage;
import com.eventeria.bookings.event.BookingEventPayload;
import com.eventeria.bookings.event.BookingEventType;
import com.eventeria.common.kafka.ProcessedEventRepository;
import com.eventeria.notifications.entity.Notification;
import com.eventeria.notifications.entity.NotificationType;
import com.eventeria.notifications.repository.NotificationRepository;
import java.time.Clock;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class BookingEventNotifier {

    public static final String CONSUMER_NAME = "notification-service";

    private final ProcessedEventRepository processedEvents;
    private final NotificationRepository notifications;
    private final UserRepository users;
    private final Clock clock;

    /** The processed-events row and the notification commit together, so a redelivery can never add a second one. */
    @Transactional
    public void notify(BookingEventMessage message) {
        if (!processedEvents.markProcessed(CONSUMER_NAME, message.messageId(), clock.instant())) {
            log.debug("Message {} was already processed, skipping", message.messageId());
            return;
        }
        BookingEventPayload payload = message.payload();
        notifications.saveAndFlush(Notification.builder()
                .user(users.getReferenceById(payload.userId()))
                .bookingId(payload.bookingId())
                .type(message.type() == BookingEventType.BOOKING_CONFIRMED
                        ? NotificationType.BOOKING_CONFIRMED
                        : NotificationType.BOOKING_CANCELLED)
                .message(messageFor(message.type(), payload))
                .build());
    }

    private static String messageFor(BookingEventType type, BookingEventPayload payload) {
        return switch (type) {
            case BOOKING_CONFIRMED -> "Booking confirmed: %d %s for %s. Reference %s."
                    .formatted(payload.quantity(), payload.quantity() == 1 ? "ticket" : "tickets",
                            payload.eventTitle(), payload.bookingReference());
            case BOOKING_CANCELLED -> "Booking cancelled: %s. Reference %s. Your tickets were released."
                    .formatted(payload.eventTitle(), payload.bookingReference());
        };
    }
}
