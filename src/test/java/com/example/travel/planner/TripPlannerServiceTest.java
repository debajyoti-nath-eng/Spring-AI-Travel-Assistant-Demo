package com.example.travel.planner;

import com.example.travel.support.FakeChatModel;
import com.example.travel.support.TestClients;
import org.junit.jupiter.api.Test;
import tools.jackson.core.JacksonException;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TripPlannerServiceTest {

    private static final String PLAN_JSON = """
            {"destination":"Kyoto","days":2,"bestSeason":"Spring and autumn",
             "itinerary":[{"day":1,"title":"Temples","activities":["Fushimi Inari","Kiyomizu-dera"]},
                          {"day":2,"title":"Food","activities":["Nishiki Market"]}],
             "packingList":["Walking shoes","Umbrella"],"estimatedBudgetEur":450}""";

    @Test
    void planMapsJsonReplyToRecord() {
        FakeChatModel model = new FakeChatModel(PLAN_JSON);
        TripPlannerService service = new TripPlannerService(TestClients.chatClient(model));

        TripPlan plan = service.plan("Kyoto", 2, "temples and food");

        assertThat(plan.destination()).isEqualTo("Kyoto");
        assertThat(plan.itinerary()).extracting(TripPlan.DayPlan::title).containsExactly("Temples", "Food");
        assertThat(plan.estimatedBudgetEur()).isEqualTo(450);

        // The output converter appended JSON format instructions with the schema of TripPlan to the prompt.
        String user = model.lastPrompt().getUserMessage().getText();
        assertThat(user).contains("Plan a 2-day trip to Kyoto").contains("JSON").contains("estimatedBudgetEur");
    }

    @Test
    void planAcceptsJsonInsideMarkdownFence() {
        // Models often wrap JSON in ```json fences; the converter strips them.
        FakeChatModel model = new FakeChatModel("```json\n" + PLAN_JSON + "\n```");
        TripPlan plan = new TripPlannerService(TestClients.chatClient(model)).plan("Kyoto", 2, "food");

        assertThat(plan.days()).isEqualTo(2);
    }

    @Test
    void suggestMapsJsonArrayToList() {
        FakeChatModel model = new FakeChatModel("""
                [{"destination":"Porto, Portugal","why":"Quiet beaches nearby"},
                 {"destination":"Split, Croatia","why":"Calm coves in May"}]""");

        List<DestinationIdea> ideas = new TripPlannerService(TestClients.chatClient(model)).suggest("beaches", 2);

        assertThat(ideas).extracting(DestinationIdea::destination).containsExactly("Porto, Portugal", "Split, Croatia");
    }

    @Test
    void replyThatIsNotJsonFails() {
        FakeChatModel model = new FakeChatModel("Sorry, I cannot help with that.");
        TripPlannerService service = new TripPlannerService(TestClients.chatClient(model));

        assertThatThrownBy(() -> service.plan("Kyoto", 2, "food")).isInstanceOf(JacksonException.class);
    }
}
