package com.example.travel.tools;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

/** The tools are plain Java methods, so they are tested without any model. */
class TravelToolsTest {

    private final ToolCallRecorder recorder = new ToolCallRecorder();
    private final TravelTools tools = new TravelTools(new BookingRepository(), recorder,
            Clock.fixed(Instant.parse("2027-03-01T10:00:00Z"), ZoneOffset.UTC));

    @Test
    void currentDateComesFromTheClock() {
        assertThat(tools.getCurrentDate()).isEqualTo("2027-03-01");
    }

    @Test
    void findBookingIgnoresCaseAndSpaces() {
        TravelTools.BookingLookup lookup = tools.findBooking("  wt-1001 ");

        assertThat(lookup.found()).isTrue();
        assertThat(lookup.booking().destination()).isEqualTo("Lisbon, Portugal");
    }

    @Test
    void unknownBookingReturnsAnErrorTheModelCanRelay() {
        TravelTools.BookingLookup lookup = tools.findBooking("WT-9999");

        assertThat(lookup.found()).isFalse();
        assertThat(lookup.error()).contains("WT-9999");
    }

    @Test
    void forecastIsDeterministicAndSeasonal() {
        TravelTools.WeatherForecast spring = tools.getWeatherForecast("Lisbon", "2027-03-12");
        TravelTools.WeatherForecast again = tools.getWeatherForecast("lisbon", "2027-03-12");
        TravelTools.WeatherForecast summer = tools.getWeatherForecast("Lisbon", "2027-07-12");

        assertThat(spring.error()).isNull();
        assertThat(again.minC()).isEqualTo(spring.minC());
        assertThat(summer.maxC()).isGreaterThan(spring.maxC());
        assertThat(spring.maxC()).isGreaterThan(spring.minC());
    }

    @Test
    void capeTownIsWarmInJanuary() {
        assertThat(tools.getWeatherForecast("Cape Town", "2027-01-15").maxC())
                .isGreaterThan(tools.getWeatherForecast("Cape Town", "2027-07-15").maxC());
    }

    @Test
    void forecastExplainsBadInput() {
        assertThat(tools.getWeatherForecast("Atlantis", "2027-03-12").error()).contains("No forecast");
        assertThat(tools.getWeatherForecast("Lisbon", "next Friday").error()).contains("yyyy-MM-dd");
    }

    @Test
    void convertsCurrencyThroughEuro() {
        assertThat(tools.convertCurrency(100, "EUR", "JPY").converted()).isEqualTo(16200.0);
        assertThat(tools.convertCurrency(108, "usd", "eur").converted()).isEqualTo(100.0);
        assertThat(tools.convertCurrency(10, "EUR", "XYZ").error()).isEqualTo("Unsupported currency");
    }

    @Test
    void recorderListsTheCallsOnce() {
        tools.getCurrentDate();
        tools.findBooking("WT-1002");

        assertThat(recorder.drain()).containsExactly("getCurrentDate()", "findBooking(WT-1002)");
        assertThat(recorder.drain()).isEmpty();
    }
}
