package com.example.travel.tools;

import java.time.LocalDate;

/** A booking of the fictional agency. Returned by the {@code findBooking} tool; Spring AI serializes it to JSON. */
public record Booking(String reference, String traveller, String destination,
                      LocalDate departure, LocalDate returnDate, String status, double priceEur) {
}
