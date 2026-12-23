package com.example.travel.tools;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Collection;

/**
 * Tool calling endpoints.
 *
 * <pre>
 * POST /api/agent           {"message": "What is the weather in Lisbon on my booking WT-1001?"}
 *                           -> {"reply": "...", "toolCalls": ["findBooking(WT-1001)", "getWeatherForecast(...)"]}
 * GET  /api/agent/bookings  -> the sample bookings, so you know which references to ask about
 * </pre>
 */
@RestController
@RequestMapping("/api/agent")
public class AgentController {

    private final AgentService agent;
    private final BookingRepository bookings;

    public AgentController(AgentService agent, BookingRepository bookings) {
        this.agent = agent;
        this.bookings = bookings;
    }

    @PostMapping
    public AgentService.AgentAnswer ask(@Valid @RequestBody AgentRequest request) {
        return agent.ask(request.message());
    }

    @GetMapping("/bookings")
    public Collection<Booking> bookings() {
        return bookings.findAll();
    }

    public record AgentRequest(@NotBlank @Size(max = 2000) String message) {
    }
}
