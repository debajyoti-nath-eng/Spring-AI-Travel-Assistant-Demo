package com.example.travel.tools;

import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** A fixed, in-memory set of sample bookings, so the tools have some "private" data the model cannot know. */
@Repository
public class BookingRepository {

    private final Map<String, Booking> bookings = Stream.of(
                    new Booking("WT-1001", "Asha Rao", "Lisbon, Portugal",
                            LocalDate.of(2027, 3, 12), LocalDate.of(2027, 3, 16), "CONFIRMED", 840.00),
                    new Booking("WT-1002", "Liam Walsh", "Kyoto, Japan",
                            LocalDate.of(2027, 4, 2), LocalDate.of(2027, 4, 11), "CONFIRMED", 2390.00),
                    new Booking("WT-1003", "Asha Rao", "Reykjavik, Iceland",
                            LocalDate.of(2027, 1, 20), LocalDate.of(2027, 1, 24), "WAITLISTED", 1275.50),
                    new Booking("WT-1004", "Marta Silva", "Cape Town, South Africa",
                            LocalDate.of(2026, 11, 5), LocalDate.of(2026, 11, 15), "COMPLETED", 1980.00))
            .collect(Collectors.toUnmodifiableMap(Booking::reference, Function.identity()));

    public Optional<Booking> findByReference(String reference) {
        return Optional.ofNullable(reference)
                .map(r -> r.strip().toUpperCase(Locale.ROOT))
                .map(bookings::get);
    }

    public Collection<Booking> findAll() {
        return bookings.values();
    }
}
