package com.eventeria.bookings;

import static org.assertj.core.api.Assertions.assertThat;

import com.eventeria.bookings.service.BookingReferenceGenerator;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class BookingReferenceGeneratorTest {

    private final BookingReferenceGenerator generator = new BookingReferenceGenerator();

    @Test
    void referencesUseThePrefixAndAnAlphabetWithoutLookAlikes() {
        for (int i = 0; i < 1000; i++) {
            assertThat(generator.next()).matches("EVT-[A-HJ-KM-NP-Z2-9]{8}");
        }
    }

    @Test
    void referencesDoNotRepeatInPractice() {
        Set<String> seen = new HashSet<>();
        for (int i = 0; i < 5000; i++) {
            seen.add(generator.next());
        }
        assertThat(seen).hasSize(5000);
    }
}
