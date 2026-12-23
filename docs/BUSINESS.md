# Wanderly Travel Assistant - Business Overview

> **Audience:** Product owners, operations teams, customer support, solution architects, and project stakeholders  
> **Status:** Demonstration of an AI-assisted travel concierge  
> **Brand context:** Wanderly Travel and Wanda are fictional

## 1. Opportunity

Travellers need fast answers about destinations, itineraries, bookings, weather, currency, and agency policies. Customer teams need consistent knowledge across many repeated questions.

Wanda demonstrates how a travel assistant can combine:

- conversational help;
- personalized itinerary suggestions;
- booking and weather lookup;
- policy-grounded answers;
- memory of an active conversation.

```mermaid
mindmap
  root((Wanda))
    Discover
      Destination ideas
      Trip style
      Best season
    Plan
      Day-by-day itinerary
      Budget estimate
      Packing list
    Assist
      Booking status
      Weather
      Currency
      Today's date
    Answer
      Baggage
      Cancellations
      Insurance
      Loyalty
    Remember
      Name
      Destination
      Preferences
```

## 2. Business objectives

| Objective | Intended outcome |
|---|---|
| Improve customer response speed | Provide immediate answers for common travel questions. |
| Support trip discovery | Convert preferences into destination and itinerary ideas. |
| Improve answer consistency | Ground policy responses in approved Wanderly documents. |
| Reduce repetitive service work | Automate lookup and frequently asked questions. |
| Demonstrate safe tool use | Distinguish factual tool results from free-form model suggestions. |
| Preserve conversational context | Remember information only within a named conversation. |

## 3. Primary users

| Persona | Goals | Key capabilities |
|---|---|---|
| Leisure traveller | Find ideas, plan a trip, understand policies | Destination ideas, itinerary, RAG answers |
| Existing customer | Check a booking or travel timing | Booking lookup, weather, date calculations |
| International traveller | Compare spending across currencies | Currency conversion |
| Customer support agent | Retrieve consistent policy details quickly | Search, RAG answers, source excerpts |
| Product evaluator | Assess Spring AI patterns in one working product | Chat, memory, tools, structured output, RAG |

## 4. Customer journey

```mermaid
journey
    title Traveller journey with Wanda
    section Discover
      Describe travel preference: 5: Traveller
      Receive destination ideas: 4: Wanda
      Select destination: 5: Traveller
    section Plan
      Set duration and interests: 5: Traveller
      Receive itinerary and budget: 4: Wanda
      Review packing guidance: 4: Traveller
    section Prepare
      Supply booking reference: 5: Traveller
      Check status and weather: 5: Wanda
      Ask policy questions: 4: Traveller
    section Follow up
      Continue in conversation: 5: Traveller
      Recall earlier preferences: 4: Wanda
```

## 5. Core business capabilities

### 5.1 Discovery and planning

Wanda accepts a destination, trip length, and interests, then creates a structured plan containing:

- a destination and day count;
- estimated budget in euros;
- best season;
- daily itinerary;
- packing recommendations.

It can also return a ranked-style list of destination ideas from a natural-language preference.

### 5.2 Booking assistance

The agent can look up a booking by reference and report traveller, destination, departure, return date, status, and price.

Four deterministic sample bookings are available:

| Reference | Traveller | Destination |
|---|---:|---|
| WT-1001 | Aisha Khan | Lisbon |
| WT-1002 | Marco Silva | Kyoto |
| WT-1003 | Priya Nair | Reykjavik |
| WT-1004 | Liam Brown | Cape Town |

These are demonstration records, not a live reservation system.

### 5.3 Contextual weather and date support

The assistant can provide a deterministic fictional forecast for supported cities and retrieve today's date. It may resolve a natural request such as "weather on my departure day" by combining booking information with the weather tool.

### 5.4 Currency support

The application converts between a fixed set of currencies using Wanderly's demonstration rates. Conversion is informational and should not be represented as a live market quotation.

### 5.5 Policy-grounded answers

Wanda answers policy questions from approved Markdown documents for:

- baggage;
- cancellations and refunds;
- travel insurance;
- loyalty and tiers.

```mermaid
flowchart LR
    Traveller["Customer question"] --> Search["Semantic search"]
    Search --> Sources["Relevant policy chunks"]
    Sources --> Context["Grounded prompt"]
    Context --> Answer["Concise answer"]
    Answer --> Evidence["Source name & score"]

    classDef step fill:#eefaf2,stroke:#25854a;
    class Traveller,Search,Sources,Context,Answer,Evidence step;
```

## 6. Business rules

### Baggage

| Rule | Policy |
|---|---|
| Included allowance | One 23 kg checked bag and one 8 kg cabin bag |
| Cabin dimensions | Maximum 55 x 40 x 23 cm |
| Extra checked bag | 45 EUR online at least 48 hours before departure; 70 EUR at airport |
| Overweight | 60 EUR from 23 kg to 32 kg |
| Sports equipment | Counts as an extra bag and requires at least 72 hours' notice |
| Delayed baggage | Essential purchases up to 50 EUR/day for five days with receipts |

### Cancellations and refunds

| Days before departure | Fee / refund |
|---|---|
| 30+ days | No fee; full refund |
| 8-29 days | 25% fee; 75% refund |
| 1-7 days | 50% fee; 50% refund |
| Under 24 hours or trip unused | No refund |

Refunds return to the original payment method within 10 working days. Waitlisted bookings are cancelled without fee. Date changes are free once if made at least 14 days before departure; later changes cost 35 EUR plus fare differences.

### Travel insurance

| Product | Premium | Main benefits |
|---|---|---|
| Basic Cover | 4% of trip price | Medical cover to 100,000 EUR; lost luggage to 1,000 EUR |
| Complete Cover | 7% of trip price | Illness/family cancellation; medical to 1,000,000 EUR; luggage to 2,500 EUR; missed connections to 500 EUR |

Insurance must be added within seven days of booking. Claims are due within 30 days after the trip and require receipts or medical documentation. Travel warnings and extreme sports exclusions apply as documented.

### Loyalty programme

| Tier | Annual miles | Benefits |
|---|---:|---|
| Explorer | 0+ | Early access to sales |
| Voyager | 3,000+ | Free seat selection and second cabin bag |
| Globetrotter | 8,000+ | Lounge access, free date changes, dedicated phone line |

Members earn one Wanderly Mile per euro spent. Miles post three days after trip completion, expire after 24 months, and redeem at 100 miles for 1 EUR off a new booking, up to half of the booking price.

## 7. Service boundaries

Wanda may:

- explain known policy rules;
- combine multiple tools for an answer;
- suggest destinations and itineraries;
- report tool or booking results;
- retain conversation context per conversation ID.

Wanda must not imply real-world execution for:

- booking creation or cancellation;
- payment or refund initiation;
- insurance activation;
- live flight availability;
- medical, legal, or financial advice;
- live weather or exchange-rate accuracy.

## 8. Experience scenarios

| Scenario | User need | Demonstrated behavior |
|---|---|---|
| "Plan 3 days in Kyoto for temples and food" | Structured itinerary | Low-temperature structured output |
| "Where should I go for quiet beaches in May?" | Destination discovery | Generic list output |
| "What's the status of WT-1003?" | Booking assistance | Tool lookup |
| "Weather on my WT-1001 departure day?" | Combined lookup | Booking plus weather tools |
| "How much is 1275.50 EUR in ISK?" | Currency conversion | Deterministic tool calculation |
| "How much extra baggage will I pay?" | Policy answer | RAG with source chunks |
| "Remember where I want to travel" | Conversational continuity | Per-conversation memory |

## 9. Success measures

| Metric | Indicative target |
|---|---|
| Policy answer accuracy | ≥95% against approved source documents in test scenarios |
| Source traceability | 100% of RAG answers expose retrieved source chunks |
| Tool correctness | 100% of supported booking, date, weather, and currency fixtures return expected values |
| Structured output validity | ≥95% valid JSON for supported models |
| Conversation isolation | 100% no history leakage across conversation IDs |
| Time to first streamed token | Improved versus waiting for complete model response |
| Invalid input handling | 400-level RFC 9457 response |

Targets should be calibrated after representative customer testing and model-provider selection.

## 10. Risks and mitigations

| Risk | Impact | Mitigation |
|---|---|---|
| Model hallucination | Incorrect advice | RAG grounding, explicit disclaimers, tool use, human escalation |
| Outdated policy content | Customer receives obsolete rules | Controlled source refresh and reload process |
| Prompt injection | Untrusted text changes behavior | Input constraints, system prompt discipline, future moderation |
| Provider outage | Feature unavailable | 2-attempt retry, 503/502 problem details, provider switching |
| PII in conversations | Privacy exposure | Conversation IDs, no persistence today, future retention policy |
| Small-model formatting failure | Invalid structured JSON | Low temperature, schema output, retry or larger model |
| Memory loss | Users lose context after restart | Document replacement options in architecture roadmap |

## 11. Rollout roadmap

```mermaid
timeline
    title Suggested evolution
    Phase 1 : Demonstration UI : Local Ollama : In-memory state
    Phase 2 : Authentication : Persistent chat memory : Booking integration
    Phase 3 : Live inventory : Live weather and payments : Audit and moderation
    Phase 4 : Tenant policies : Analytics : Vector-store and model observability
```

## 12. Scope statement

This repository is an educational and demonstrative implementation of Spring AI patterns. It does not provide real travel booking, regulated insurance, refunds, medical advice, or live provider data. Before production use, business owners must approve the source documents, provider choices, privacy terms, escalation procedures, and operating controls.
