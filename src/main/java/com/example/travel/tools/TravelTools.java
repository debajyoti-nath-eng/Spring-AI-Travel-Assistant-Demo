package com.example.travel.tools;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Locale;
import java.util.Map;

/**
 * Tools the model may call. Each {@link Tool} method becomes a function definition (name, description and a JSON
 * schema of the parameters) that is sent to the model with the prompt. When the model answers "call
 * findBooking with WT-1001", Spring AI runs the method, sends the result back and lets the model write the final
 * answer. The descriptions matter: they are all the model knows about a tool.
 *
 * <p>All data here is fake and deterministic so that answers can be checked.
 */
@Component
public class TravelTools {

    /** Fixed exchange rates: units of the currency for one euro. */
    static final Map<String, Double> RATES_PER_EUR = Map.of(
            "EUR", 1.0, "USD", 1.08, "GBP", 0.85, "JPY", 162.0, "INR", 90.0,
            "ISK", 150.0, "ZAR", 19.5, "CHF", 0.95);

    /**
     * Typical climate per city: base temperature for Dec-Feb, Mar-May, Jun-Aug and Sep-Nov (so Cape Town, in the
     * southern hemisphere, is warmest in the first slot), plus a dry and a wet condition.
     */
    private static final Map<String, Climate> CLIMATES = Map.of(
            "lisbon", new Climate(new int[] {12, 17, 26, 19}, "sunny", "light rain"),
            "kyoto", new Climate(new int[] {5, 15, 30, 18}, "clear", "showers"),
            "reykjavik", new Climate(new int[] {0, 4, 12, 5}, "cloudy", "snow showers"),
            "cape town", new Climate(new int[] {24, 19, 13, 18}, "sunny", "windy"),
            "paris", new Climate(new int[] {6, 14, 24, 13}, "partly cloudy", "rain"),
            "new york", new Climate(new int[] {2, 14, 28, 15}, "clear", "rain"));

    private final BookingRepository bookings;
    private final ToolCallRecorder recorder;
    private final Clock clock;

    public TravelTools(BookingRepository bookings, ToolCallRecorder recorder, Clock clock) {
        this.bookings = bookings;
        this.recorder = recorder;
        this.clock = clock;
    }

    @Tool(description = "Get today's date in ISO format (yyyy-MM-dd). Use it to work out dates such as 'tomorrow'.")
    public String getCurrentDate() {
        recorder.record("getCurrentDate()");
        return LocalDate.now(clock).toString();
    }

    @Tool(description = "Look up a Wanderly Travel booking by its reference, for example WT-1001. "
            + "Returns the traveller, destination, dates, status and price.")
    public BookingLookup findBooking(@ToolParam(description = "Booking reference such as WT-1001") String reference) {
        recorder.record("findBooking(" + reference + ")");
        return bookings.findByReference(reference)
                .map(b -> new BookingLookup(true, b, null))
                .orElseGet(() -> new BookingLookup(false, null, "No booking with reference " + reference));
    }

    @Tool(description = "Get the weather forecast for a city on a given date. "
            + "Supported cities: Lisbon, Kyoto, Reykjavik, Cape Town, Paris, New York.")
    public WeatherForecast getWeatherForecast(
            @ToolParam(description = "City name, for example Lisbon") String city,
            @ToolParam(description = "Date in ISO format yyyy-MM-dd") String date) {
        recorder.record("getWeatherForecast(" + city + ", " + date + ")");
        LocalDate day;
        try {
            day = LocalDate.parse(date.strip());
        } catch (DateTimeParseException | NullPointerException e) {
            return WeatherForecast.error(city, "Date must be in the format yyyy-MM-dd, got: " + date);
        }
        Climate climate = CLIMATES.get(city == null ? "" : city.strip().toLowerCase(Locale.ROOT));
        if (climate == null) {
            return WeatherForecast.error(city, "No forecast available for " + city);
        }
        int season = (day.getMonthValue() % 12) / 3;               // 0 = Dec-Feb, 1 = Mar-May, 2 = Jun-Aug, 3 = Sep-Nov
        int base = climate.temperatures()[season];
        int wobble = Math.floorMod(day.getDayOfYear() * 7 + city.length(), 5) - 2;   // -2..+2, deterministic
        String condition = Math.floorMod(day.getDayOfYear(), 3) == 0 ? climate.wetCondition() : climate.dryCondition();
        return new WeatherForecast(city.strip(), day.toString(), condition, base + wobble - 4, base + wobble + 3, null);
    }

    @Tool(description = "Convert an amount of money between currencies using Wanderly's fixed rates. "
            + "Supported: EUR, USD, GBP, JPY, INR, ISK, ZAR, CHF.")
    public CurrencyConversion convertCurrency(
            @ToolParam(description = "Amount to convert") double amount,
            @ToolParam(description = "ISO code of the source currency, for example EUR") String from,
            @ToolParam(description = "ISO code of the target currency, for example JPY") String to) {
        recorder.record("convertCurrency(" + amount + ", " + from + ", " + to + ")");
        Double fromRate = RATES_PER_EUR.get(from == null ? "" : from.strip().toUpperCase(Locale.ROOT));
        Double toRate = RATES_PER_EUR.get(to == null ? "" : to.strip().toUpperCase(Locale.ROOT));
        if (fromRate == null || toRate == null) {
            return new CurrencyConversion(amount, from, 0, to, "Unsupported currency");
        }
        double converted = Math.round(amount / fromRate * toRate * 100.0) / 100.0;
        return new CurrencyConversion(amount, from.toUpperCase(Locale.ROOT), converted, to.toUpperCase(Locale.ROOT), null);
    }

    private record Climate(int[] temperatures, String dryCondition, String wetCondition) {
    }

    /** Result of {@link #findBooking}: either a booking or an error message the model can relay. */
    public record BookingLookup(boolean found, Booking booking, String error) {
    }

    public record WeatherForecast(String city, String date, String condition, Integer minC, Integer maxC, String error) {
        static WeatherForecast error(String city, String message) {
            return new WeatherForecast(city, null, null, null, null, message);
        }
    }

    public record CurrencyConversion(double amount, String from, double converted, String to, String error) {
    }
}
