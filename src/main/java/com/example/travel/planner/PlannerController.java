package com.example.travel.planner;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Structured output endpoints.
 *
 * <pre>
 * POST /api/planner/plan     {"destination": "Kyoto", "days": 3, "interests": "temples and food"} -> TripPlan JSON
 * POST /api/planner/ideas    {"preference": "quiet beaches in Europe", "count": 3}               -> [DestinationIdea]
 * </pre>
 */
@RestController
@RequestMapping("/api/planner")
public class PlannerController {

    private final TripPlannerService planner;

    public PlannerController(TripPlannerService planner) {
        this.planner = planner;
    }

    @PostMapping("/plan")
    public TripPlan plan(@Valid @RequestBody PlanRequest request) {
        return planner.plan(request.destination(), request.days(), request.interests());
    }

    @PostMapping("/ideas")
    public List<DestinationIdea> ideas(@Valid @RequestBody IdeasRequest request) {
        return planner.suggest(request.preference(), request.count());
    }

    public record PlanRequest(@NotBlank @Size(max = 80) String destination,
                              @Min(1) @Max(7) int days,
                              @NotBlank @Size(max = 200) String interests) {
    }

    public record IdeasRequest(@NotBlank @Size(max = 200) String preference,
                               @Min(1) @Max(5) int count) {
    }
}
