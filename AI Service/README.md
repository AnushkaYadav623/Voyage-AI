# TripSync AI Service

[![Python Version](https://img.shields.io/badge/python-3.12%2B-blue.svg)](https://www.python.org/)
[![FastAPI](https://img.shields.io/badge/FastAPI-0.115%2B-green.svg)](https://fastapi.tiangolo.com/)
[![Pydantic v2](https://img.shields.io/badge/Pydantic-v2.10%2B-orange.svg)](https://docs.pydantic.dev/)
[![Google Gemini API](https://img.shields.io/badge/Gemini-2.5--flash-purple.svg)](https://ai.google.dev/)
[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)

---

## 1. Overview

**TripSync AI Service** is a dedicated microservice built with **FastAPI** and the **Google GenAI SDK** that powers intelligent group travel planning for the TripSync platform. It solves the hardest challenges in group travel:

- **Preference Aggregation:** Reconciles disparate budgets, overlapping availability dates, and conflicting interests across multiple members.
- **Tailored Destination Discovery:** Evaluates candidate destinations against collective criteria with quantitative suitability scoring.
- **Day-by-Day Itinerary Generation:** Crafts balanced, time-slotted daily plans (morning, afternoon, evening) with deterministic budget tracking.
- **Democratic Conflict Resolution:** Generates actionable compromise alternatives to resolve group friction without forcing decisions.
- **Budget Optimization:** Proposes targeted line-item cost reductions while evaluating per-member affordability.
- **Iterative Itinerary Modification:** Applies user edits and adjustments while strictly honoring confirmed, locked group activities.

The service uses structured JSON outputs (`response_mime_type="application/json"` with Pydantic schemas) to guarantee deterministic, machine-readable responses backed by **Google Gemini 2.5 Flash**.

---

## 2. Architecture & Data Flow

The TripSync AI service operates as an internal backend worker within the broader TripSync system architecture:

```text
+-------------------+             +-----------------------+             +----------------------+             +-----------------------+
|   React Frontend  |  HTTP/REST  |   Spring Boot Backend |  HTTP/REST  |  Python AI Service   |  Google SDK |   Google Gemini API   |
|   (Web Client)    | ----------> |   (Core Domain & DB)  | ----------> |   (FastAPI Worker)   | ----------> | (gemini-3.5-flash-lite) |
|                   | <---------- |                       | <---------- |                      | <---------- |                       |
+-------------------+             +-----------------------+             +----------------------+             +-----------------------+
                                              |                                     |
                                     Stores user trips,                    Calculates budget
                                     votes, and states                     overlaps & validates
                                                                           JSON schemas
```

### Architectural Principles
1. **Internal Service Security:** Not exposed directly to public clients; access requires the `X-Internal-API-Key` header verified via constant-time comparison (`hmac.compare_digest`).
2. **Deterministic Computation:** Mathematical calculations (totals, per-person costs, budget status, date overlaps) are calculated deterministically via Python `Decimal` arithmetic rather than left to LLM estimation.
3. **Structured Outputs:** Gemini generates structured payloads constrained by Pydantic models, eliminating unpredictable markdown formatting.
4. **Idempotency & Tracing:** Every incoming request receives or propagates an `X-Request-ID` correlation header through request state and response headers.

---

## 3. Technology Stack

| Component | Technology | Version | Purpose |
| :--- | :--- | :--- | :--- |
| **Language** | Python | 3.12+ | Core runtime language |
| **Web Framework** | FastAPI | 0.115+ | High-performance asynchronous REST API |
| **Data Validation** | Pydantic / Pydantic Settings | 2.10+ | Schema validation, parsing, environment configuration |
| **ASGI Server** | Uvicorn (standard) | 0.32+ | Production-grade ASGI web server |
| **AI / LLM SDK** | google-genai | 1.0+ | Official Google Gemini GenAI SDK |
| **HTTP Client** | HTTPX | 0.28+ | Underlying client for testing and SDK transports |
| **Testing** | Pytest / pytest-mock | 8.3+ | Unit, integration, and contract test runner |
| **Containerization** | Docker | Multi-stage | Production deployment artifact |

---

## 4. Project Structure

```text
ai-service/
├── app/
│   ├── __init__.py
│   ├── main.py                  # FastAPI app factory, lifespan, and middleware
│   ├── api/
│   │   ├── __init__.py
│   │   ├── dependencies.py      # Dependency injection providers for services
│   │   └── routes.py            # API route definitions and request dispatching
│   ├── core/
│   │   ├── __init__.py
│   │   ├── config.py            # Pydantic Settings and environment configuration
│   │   ├── exceptions.py        # Centralized exception classes and handlers
│   │   ├── logging_config.py    # Structured logging configuration
│   │   └── security.py          # Internal API key validation dependency
│   ├── prompts/
│   │   ├── __init__.py
│   │   ├── preference_prompts.py      # System instructions and prompts for preferences
│   │   ├── recommendation_prompts.py  # Destination recommendation prompts
│   │   ├── itinerary_prompts.py       # Itinerary generation prompts
│   │   ├── conflict_prompts.py        # Conflict resolution prompts
│   │   ├── budget_prompts.py          # Budget optimization prompts
│   │   └── modification_prompts.py    # Itinerary modification prompts
│   ├── schemas/
│   │   ├── __init__.py
│   │   ├── common.py            # Common error, status, and health check schemas
│   │   ├── preferences.py       # Preference aggregation request/response schemas
│   │   ├── recommendations.py   # Destination recommendation schemas
│   │   ├── itinerary.py         # Itinerary generation schemas & domain models
│   │   ├── conflicts.py         # Conflict resolution schemas
│   │   ├── budget.py            # Budget optimization schemas
│   │   └── modification.py      # Itinerary modification schemas
│   ├── services/
│   │   ├── __init__.py
│   │   ├── gemini_service.py          # Gemini API wrapper with structured outputs
│   │   ├── preference_service.py      # Preference analysis orchestration
│   │   ├── recommendation_service.py  # Recommendation orchestration
│   │   ├── itinerary_service.py       # Itinerary generation orchestration
│   │   ├── conflict_service.py        # Conflict mediation orchestration
│   │   ├── budget_service.py          # Budget optimization orchestration
│   │   └── modification_service.py    # Modification & locked item preservation
│   └── utils/
│       ├── __init__.py
│       └── calculations.py      # Decimal math, budget overlap, and date overlap
├── tests/
│   ├── __init__.py
│   ├── conftest.py              # Pytest fixtures, mock service builders, and overrides
│   ├── test_health.py           # Health endpoint tests
│   ├── test_preferences.py      # Preference analysis endpoint tests
│   ├── test_recommendations.py  # Destination recommendation tests
│   ├── test_itinerary.py        # Itinerary generation tests
│   ├── test_conflicts.py        # Conflict mediation tests
│   ├── test_budget.py           # Budget optimization tests
│   ├── test_modification.py     # Itinerary modification tests
│   ├── test_validation.py       # Cross-cutting validation and error code tests
│   ├── test_calculations.py     # Pure unit tests for mathematical calculations
│   └── test_integration.py     # Live Gemini integration tests (skipped if key missing)
├── Dockerfile                   # Production container definition
├── requirements.txt             # Production dependencies
└── README.md                    # Service documentation
```

---

## 5. Prerequisites

- **Python:** Version 3.12 or newer.
- **Google Gemini API Key:** An active key from [Google AI Studio](https://aistudio.google.com/).
- **Shared Secret Key:** A secure random string for `INTERNAL_API_KEY` shared with the Spring Boot backend.

---

## 6. Installation

### 1. Clone the repository and navigate to the directory
```bash
cd Voyage-AI-main/ai-service
```

### 2. Create and activate a Python virtual environment
On Linux / macOS:
```bash
python3 -m venv .venv
source .venv/bin/activate
```

On Windows (PowerShell):
```powershell
python -m venv .venv
.venv\Scripts\Activate.ps1
```

### 3. Install dependencies
```bash
pip install --upgrade pip
pip install -r requirements.txt
```

---

## 7. Configuration

Create a `.env` file in the root of `ai-service/` by copying the template below:

```bash
cp .env.example .env
```

### Environment Variables Reference

| Variable | Type | Default | Description |
| :--- | :--- | :--- | :--- |
| `GEMINI_API_KEY` | String (Secret) | *Required* | API key for Google Gemini GenAI SDK |
| `INTERNAL_API_KEY` | String (Secret) | *Required* | Shared secret key for incoming `X-Internal-API-Key` validation |
| `GEMINI_MODEL` | String | `gemini-3.5-flash-lite` | Gemini model identifier |
| `GEMINI_TIMEOUT_MS` | Integer | `60000` | Request timeout in milliseconds (minimum 1000) |
| `GEMINI_MAX_RETRIES` | Integer | `3` | Maximum automatic retries on transient errors (429, 503) |
| `GEMINI_TEMPERATURE` | Float | `0.7` | Sampling temperature between `0.0` and `2.0` |
| `ENVIRONMENT` | String | `development` | Environment name (`development`, `testing`, `production`) |
| `LOG_LEVEL` | String | `INFO` | Logging level (`DEBUG`, `INFO`, `WARNING`, `ERROR`) |
| `SERVICE_NAME` | String | `tripsync-ai` | Service identifier reported in health checks and logs |
| `SERVICE_VERSION` | String | `1.0.0` | Current service semantic version |
| `MAX_REQUEST_SIZE_MB`| Integer | `5` | Maximum allowable request body size in megabytes |

---

## 8. Running Locally

Start the ASGI development server using Uvicorn:

```bash
uvicorn app.main:app --host 0.0.0.0 --port 8000 --reload
```

- **Health Check:** `http://localhost:8000/health`
- **Interactive Swagger Documentation:** `http://localhost:8000/docs`
- **ReDoc Documentation:** `http://localhost:8000/redoc`

---

## 9. Running with Docker

### Build Docker Image
```bash
docker build -t tripsync-ai-service:latest .
```

### Run Docker Container
```bash
docker run -d \
  --name tripsync-ai \
  -p 8000:8000 \
  -e GEMINI_API_KEY="your-gemini-api-key" \
  -e INTERNAL_API_KEY="your-shared-internal-key" \
  -e ENVIRONMENT="production" \
  tripsync-ai-service:latest
```

---

## 10. API Endpoints Overview

| Method | Endpoint | Description | Auth Required |
| :--- | :--- | :--- | :---: |
| `GET` | `/health` | Service health status and timestamp | No |
| `POST` | `/ai/analyze-preferences` | Aggregate group preferences and evaluate feasibility | Yes |
| `POST` | `/ai/recommend-destinations`| Generate destination recommendations with scores | Yes |
| `POST` | `/ai/generate-itinerary` | Generate day-by-day itinerary with budget summary | Yes |
| `POST` | `/ai/resolve-conflicts` | Generate compromise options for group conflicts | Yes |
| `POST` | `/ai/optimize-budget` | Optimize expenses and analyze member affordability | Yes |
| `POST` | `/ai/modify-itinerary` | Modify itinerary while preserving locked activities | Yes |

---

## 11. API Documentation & Complete Examples

All protected endpoints require the following HTTP headers:
- `X-Internal-API-Key: <INTERNAL_API_KEY>`
- `Content-Type: application/json`
- `X-Request-ID: <optional-uuid>` (assigned automatically if omitted)

---

### 11.1 Health Check (`GET /health`)
Verifies service liveness and current version.

#### Request
```http
GET /health HTTP/1.1
Host: localhost:8000
```

#### Response (200 OK)
```json
{
  "status": "healthy",
  "service": "tripsync-ai",
  "version": "1.0.0",
  "timestamp": "2026-11-29T22:30:00.123456+00:00"
}
```

---

### 11.2 Analyze Preferences (`POST /ai/analyze-preferences`)
Aggregates individual member preferences, computes overlapping budgets and dates, identifies conflicts, and provides an overall feasibility evaluation.

#### Request Body
```json
{
  "trip_id": "trip-001",
  "group_size": 3,
  "currency": "USD",
  "departure_location": "New York",
  "start_date": "2025-06-01",
  "end_date": "2025-06-07",
  "duration_days": 7,
  "members": [
    {
      "member_id": "user-1",
      "min_budget": 500.0,
      "max_budget": 1500.0,
      "available_from": "2025-06-01",
      "available_to": "2025-06-07",
      "preferred_destinations": ["Spain", "Portugal"],
      "interests": ["hiking", "photography"],
      "food_preferences": ["seafood", "tapas"],
      "dietary_restrictions": ["none"],
      "accommodation_preference": "hotel",
      "transport_preference": "walking",
      "activities_liked": ["trekking", "sightseeing"],
      "activities_to_avoid": ["nightclubs"]
    },
    {
      "member_id": "user-2",
      "min_budget": 800.0,
      "max_budget": 2000.0,
      "available_from": "2025-06-01",
      "available_to": "2025-06-08",
      "preferred_destinations": ["Spain", "Italy"],
      "interests": ["food", "culture"],
      "food_preferences": ["local cuisine", "wine"],
      "dietary_restrictions": ["vegetarian"],
      "accommodation_preference": "hotel",
      "transport_preference": "public transit",
      "activities_liked": ["museums", "dining"],
      "activities_to_avoid": ["extreme sports"]
    },
    {
      "member_id": "user-3",
      "min_budget": 600.0,
      "max_budget": 1800.0,
      "available_from": "2025-05-31",
      "available_to": "2025-06-07",
      "preferred_destinations": ["Portugal", "Spain"],
      "interests": ["adventure", "hiking"],
      "food_preferences": ["street food"],
      "dietary_restrictions": ["none"],
      "accommodation_preference": "villa",
      "transport_preference": "rental car",
      "activities_liked": ["rafting", "camping"],
      "activities_to_avoid": ["long museum tours"]
    }
  ]
}
```

#### Response (200 OK)
```json
{
  "request_id": "9b1deb4d-3b7d-4bad-9bdd-2b0d7b3dcb6d",
  "trip_id": "trip-001",
  "group_summary": "Active group with strong mutual interest in outdoor exploration, Mediterranean destinations, and local culinary experiences.",
  "overall_travel_style": "Active cultural exploration with outdoor highlights",
  "common_interests": ["hiking", "culture", "local food"],
  "common_preferences": [
    {
      "category": "destinations",
      "items": ["Spain", "Portugal"],
      "member_count": 3,
      "total_members": 3
    },
    {
      "category": "activities",
      "items": ["scenic hiking", "historic walking tours"],
      "member_count": 3,
      "total_members": 3
    }
  ],
  "common_constraints": [
    "Dietary: 1 member is vegetarian",
    "Pacing: Avoid consecutive museum-heavy days"
  ],
  "budget_overlap": {
    "min_budget": 800.0,
    "max_budget": 1500.0,
    "has_overlap": true,
    "details": "Mutually viable individual budget window: $800.00 - $1,500.00 USD"
  },
  "date_overlap": {
    "start_date": "2025-06-01",
    "end_date": "2025-06-07",
    "has_overlap": true,
    "details": "Common availability window: 2025-06-01 to 2025-06-07"
  },
  "conflicting_preferences": [
    {
      "category": "accommodation",
      "description": "User 1 & User 2 prefer central hotels; User 3 prefers a shared rental villa.",
      "affected_member_ids": ["user-1", "user-2", "user-3"],
      "severity": "low"
    }
  ],
  "feasibility": {
    "is_feasible": true,
    "confidence": "high",
    "details": "Dates align perfectly and budgets overlap between $800 and $1,500 per traveler.",
    "challenges": ["Balancing intense adventure activities with relaxed cultural pacing"]
  },
  "suggested_next_steps": [
    "Agree on destination (Spain vs Portugal)",
    "Shortlist apartment-hotel accommodation balancing hotel service with villa space"
  ],
  "assumptions": ["Budget ranges include flights, lodging, meals, and local activities"],
  "generated_at": "2026-11-29T22:30:00Z"
}
```

---

### 11.3 Recommend Destinations (`POST /ai/recommend-destinations`)
Evaluates destination candidates against group parameters, generating qualitative suitability labels and cost projections.

#### Request Body
```json
{
  "trip_id": "trip-001",
  "group_size": 4,
  "currency": "USD",
  "departure_location": "London",
  "duration_days": 5,
  "min_budget": 1000.0,
  "max_budget": 3000.0,
  "interests": ["history", "food", "architecture"],
  "preferred_environments": ["city", "coastal"],
  "activities": ["sightseeing", "dining"],
  "accommodation_preference": "boutique hotel",
  "transport_preference": "walkable",
  "constraints": ["Direct flights preferred"]
}
```

#### Response (200 OK)
```json
{
  "request_id": "a1b2c3d4-e5f6-7890-abcd-ef1234567890",
  "trip_id": "trip-001",
  "recommendations": [
    {
      "name": "Barcelona",
      "country": "Spain",
      "description": "Catalan capital blending Gothic architecture, Gaudi landmarks, and lively coastal beaches.",
      "suitability_score": 0.94,
      "suitability_label": "Highly Suitable",
      "estimated_total_cost": 2400.0,
      "estimated_per_person_cost": 600.0,
      "budget_compatibility": "Well within budget",
      "preference_match_details": [
        "Architecture matches Gaudi masterpieces",
        "Coastal setting matches preference",
        "World-renowned food and tapas culture"
      ],
      "main_attractions": ["Sagrada Familia", "Park Guell", "Gothic Quarter"],
      "advantages": ["Walkable historic core", "Direct 2-hour flight from London", "Great public transit"],
      "disadvantages": ["Busy tourist crowds during midday"],
      "reasons": ["Delivers ideal balance of architecture, dining, and seaside walks."],
      "assumptions": ["Accommodation calculated based on 2 twin rooms in central Eixample."]
    }
  ],
  "group_size": 4,
  "currency": "USD",
  "disclaimer": "Destination estimates are advisory projections and subject to seasonal pricing fluctuations and flight availability.",
  "generated_at": "2026-11-29T22:30:00Z"
}
```

---

### 11.4 Generate Itinerary (`POST /ai/generate-itinerary`)
Creates an actionable day-by-day travel plan with morning, afternoon, and evening activities, transit notes, dining options, and categorized budget calculations.

#### Request Body
```json
{
  "trip_id": "trip-001",
  "destination": "Paris",
  "country": "France",
  "start_date": "2025-07-01",
  "end_date": "2025-07-03",
  "duration_days": 3,
  "num_travelers": 4,
  "currency": "EUR",
  "min_budget": 2000.0,
  "max_budget": 5000.0,
  "interests": ["art", "food", "history"],
  "activities": ["museum visits", "wine tasting"],
  "food_preferences": ["French bistro", "boulangerie"],
  "dietary_restrictions": ["none"],
  "accommodation_preference": "boutique hotel",
  "transport_preference": "metro"
}
```

#### Response (200 OK)
```json
{
  "request_id": "f8e7d6c5-b4a3-2109-8765-43210fedcba9",
  "trip_id": "trip-001",
  "destination": "Paris",
  "country": "France",
  "duration_days": 3,
  "days": [
    {
      "day_number": 1,
      "date": "2025-07-01",
      "morning": {
        "activity": "Louvre Museum Tour",
        "location": "Rue de Rivoli",
        "description": "Guided highlights tour including the Mona Lisa, Winged Victory, and Venus de Milo.",
        "estimated_duration_hours": 3.0,
        "estimated_cost": 120.0,
        "transport_suggestion": "Metro Line 1 to Palais Royal",
        "meal_suggestion": "Coffee and croissants at Cafe Marly",
        "leisure_suggestion": "Stroll through the Tuileries Garden"
      },
      "afternoon": {
        "activity": "Seine River Cruise",
        "location": "Pont de Bir-Hakeim",
        "description": "Sightseeing river cruise showcasing historic bridges and Parisian monuments.",
        "estimated_duration_hours": 2.0,
        "estimated_cost": 80.0,
        "transport_suggestion": "Metro Line 1 to Line 6",
        "meal_suggestion": "Bistro lunch in Saint-Germain",
        "leisure_suggestion": "Relax at an outdoor terrace"
      },
      "evening": {
        "activity": "Dinner at Montmartre",
        "location": "Montmartre Hill",
        "description": "Classic French bistro dinner with views of the sunset over Paris.",
        "estimated_duration_hours": 3.0,
        "estimated_cost": 200.0,
        "transport_suggestion": "Metro Line 12 to Abbesses",
        "meal_suggestion": "Duck confit or boeuf bourguignon",
        "leisure_suggestion": "Evening walk around Place du Tertre"
      },
      "daily_estimated_cost": 400.0,
      "notes": "Comfortable footwear is recommended for Montmartre's steep steps."
    }
  ],
  "accommodation_suggestions": [
    {
      "type": "Boutique Hotel",
      "description": "Charming hotel in Saint-Germain-des-Pres.",
      "estimated_nightly_cost": 300.0,
      "notes": "Centrally positioned within walking distance of major metro hubs."
    }
  ],
  "budget_summary": {
    "total_estimated_cost": 2100.0,
    "per_person_cost": 525.0,
    "accommodation_total": 600.0,
    "transport_total": 225.0,
    "food_total": 525.0,
    "activity_total": 600.0,
    "miscellaneous_total": 150.0,
    "budget_status": "within_budget",
    "budget_difference": 2900.0
  },
  "planning_notes": ["Purchase Paris Museum Passes in advance to skip main ticketing queues."],
  "assumptions": ["Estimates based on 4 adult travelers sharing twin rooms."],
  "disclaimer": "Itinerary schedule and costs are advisory subject to vendor changes and seasonal pricing.",
  "generated_at": "2026-11-29T22:30:00Z"
}
```

---

### 11.5 Resolve Conflicts (`POST /ai/resolve-conflicts`)
Mediates disputes between group members, producing viable compromise options without auto-resolving them.

#### Request Body
```json
{
  "trip_id": "trip-001",
  "group_size": 4,
  "currency": "USD",
  "conflicts": [
    {
      "conflict_id": "conflict-1",
      "category": "destination",
      "description": "Members disagree on destination environment",
      "members": [
        {"member_id": "user-1", "preference": "Mountain hiking retreat"},
        {"member_id": "user-2", "preference": "Coastal beach relaxation"}
      ],
      "severity": "high"
    }
  ],
  "constraints": ["Maximum 5-hour travel time"]
}
```

#### Response (200 OK)
```json
{
  "request_id": "c1d2e3f4-5678-90ab-cdef-1234567890ab",
  "trip_id": "trip-001",
  "resolutions": [
    {
      "conflict_id": "conflict-1",
      "category": "destination",
      "analysis": "Disagreement stems from contrasting desire for intense physical activity vs restful leisure.",
      "underlying_reason": "Divergent energy expectations and personal travel fatigue levels.",
      "alternatives": [
        {
          "option_number": 1,
          "title": "Hybrid Coastal & Mountain Region (Mallorca / French Riviera)",
          "description": "Choose a base that combines coastal beaches with mountain trails within 45 minutes drive.",
          "advantages": ["Satisfies both desires without changing hotels", "Great scenic variety"],
          "disadvantages": ["Requires renting a car"],
          "satisfied_preferences": ["Mountain hiking for User 1", "Beach relaxation for User 2"],
          "trade_offs": ["Daily travel between coast and mountain trails"],
          "affected_members": ["user-1", "user-2"]
        },
        {
          "option_number": 2,
          "title": "Split Trip (2 Days Mountain, 3 Days Beach)",
          "description": "Dedicate the first 2 days to an alpine lodge, followed by 3 days at a seaside resort.",
          "advantages": ["Complete focus on each activity tier"],
          "disadvantages": ["Mid-trip packing and transit"],
          "satisfied_preferences": ["Full alpine immersion", "Full coastal immersion"],
          "trade_offs": ["One afternoon dedicated to transit between locations"],
          "affected_members": ["user-1", "user-2"]
        }
      ],
      "suggested_fair_solution": "Option 1: Hybrid Region (Mallorca or French Riviera)",
      "reasoning": "Minimizes packing overhead while giving both members access to their primary preferences daily."
    }
  ],
  "general_recommendations": [
    "Dedicate at least one afternoon to independent activities.",
    "Reconvene for shared group dinners each evening."
  ],
  "disclaimer": "AI-suggested conflict resolutions are advisory recommendations designed to foster group consensus. Conflicts are NOT auto-resolved; final decisions remain subject to group discussion, member consent, and democratic voting.",
  "generated_at": "2026-11-29T22:30:00Z"
}
```

---

### 11.6 Optimize Budget (`POST /ai/optimize-budget`)
Provides categorized cost optimization recommendations, calculates potential savings, and verifies each member's personal spending bounds.

#### Request Body
```json
{
  "trip_id": "trip-001",
  "group_size": 4,
  "currency": "USD",
  "trip_duration_days": 5,
  "destination": "Bali",
  "total_budget": 8000.0,
  "member_budgets": [
    {"member_id": "user-1", "min_budget": 1000.0, "max_budget": 2500.0},
    {"member_id": "user-2", "min_budget": 1500.0, "max_budget": 3000.0},
    {"member_id": "user-3", "min_budget": 800.0, "max_budget": 2000.0},
    {"member_id": "user-4", "min_budget": 1200.0, "max_budget": 2500.0}
  ],
  "expenses": [
    {"category": "accommodation", "estimated_cost": 3000.0},
    {"category": "transportation", "estimated_cost": 2000.0},
    {"category": "food", "estimated_cost": 1500.0},
    {"category": "activities", "estimated_cost": 1000.0},
    {"category": "miscellaneous", "estimated_cost": 500.0}
  ],
  "priorities": ["food", "activities"]
}
```

#### Response (200 OK)
```json
{
  "request_id": "e2f3a4b5-c6d7-8901-2345-6789abcdef01",
  "trip_id": "trip-001",
  "optimization": {
    "original_total": 8000.0,
    "optimized_total": 6500.0,
    "total_savings": 1500.0,
    "per_person_original": 2000.0,
    "per_person_optimized": 1625.0,
    "per_person_savings": 375.0,
    "budget_status": "within_budget",
    "suggestions": [
      {
        "category": "accommodation",
        "current_cost": 3000.0,
        "suggested_cost": 2200.0,
        "savings": 800.0,
        "suggestion": "Reserve a private 4-bedroom villa rather than multiple separate hotel suites.",
        "description": "Shared luxury villas in Seminyak or Ubud offer superior amenities at reduced per-person cost.",
        "trade_off": "Self-catering breakfast instead of hotel buffet",
        "impact": "low"
      },
      {
        "category": "transportation",
        "current_cost": 2000.0,
        "suggested_cost": 1300.0,
        "savings": 700.0,
        "suggestion": "Hire a dedicated private van driver for group excursions.",
        "description": "Fixed daily driver hire is significantly cheaper than ad-hoc taxis for 4 people.",
        "trade_off": "Group must coordinate departure times together",
        "impact": "low"
      }
    ],
    "expense_breakdown": [
      {"category": "accommodation", "estimated_cost": 2200.0, "notes": "Private villa"},
      {"category": "transportation", "estimated_cost": 1300.0, "notes": "Dedicated private van"},
      {"category": "food", "estimated_cost": 1500.0, "notes": "Priority preserved"},
      {"category": "activities", "estimated_cost": 1000.0, "notes": "Priority preserved"},
      {"category": "miscellaneous", "estimated_cost": 500.0, "notes": "Emergency contingency"}
    ]
  },
  "member_budget_analysis": [
    {
      "member_id": "user-1",
      "min_budget": 1000.0,
      "max_budget": 2500.0,
      "per_person_cost": 1625.0,
      "status": "within_budget",
      "difference": 875.0
    },
    {
      "member_id": "user-2",
      "min_budget": 1500.0,
      "max_budget": 3000.0,
      "per_person_cost": 1625.0,
      "status": "within_budget",
      "difference": 1375.0
    },
    {
      "member_id": "user-3",
      "min_budget": 800.0,
      "max_budget": 2000.0,
      "per_person_cost": 1625.0,
      "status": "within_budget",
      "difference": 375.0
    },
    {
      "member_id": "user-4",
      "min_budget": 1200.0,
      "max_budget": 2500.0,
      "per_person_cost": 1625.0,
      "status": "within_budget",
      "difference": 875.0
    }
  ],
  "recommendations": [
    "Book villa 2 months in advance for early-bird discounts.",
    "Use group dining cash pool for hassle-free shared meal settlement."
  ],
  "disclaimer": "Budget optimization figures are advisory estimates.",
  "assumptions": ["Calculations assume full party of 4 travelers participates throughout."],
  "generated_at": "2026-11-29T22:30:00Z"
}
```

---

### 11.7 Modify Itinerary (`POST /ai/modify-itinerary`)
Updates specific days and time slots while strictly preserving locked activities agreed upon by the group.

#### Request Body
```json
{
  "trip_id": "trip-001",
  "destination": "Paris",
  "country": "France",
  "duration_days": 3,
  "start_date": "2025-07-01",
  "end_date": "2025-07-03",
  "num_travelers": 4,
  "currency": "EUR",
  "current_itinerary": [
    {
      "day_number": 1,
      "date": "2025-07-01",
      "morning": {
        "activity": "Louvre Museum Tour",
        "location": "Rue de Rivoli",
        "description": "Guided visit",
        "estimated_duration_hours": 3.0,
        "estimated_cost": 120.0
      },
      "afternoon": {
        "activity": "Seine River Cruise",
        "location": "Pont de Bir-Hakeim",
        "description": "River cruise",
        "estimated_duration_hours": 2.0,
        "estimated_cost": 80.0
      },
      "evening": {
        "activity": "Dinner at Montmartre",
        "location": "Montmartre",
        "description": "Bistro dinner",
        "estimated_duration_hours": 3.0,
        "estimated_cost": 200.0
      },
      "daily_estimated_cost": 400.0
    }
  ],
  "locked_activity_ids": ["Louvre Museum Tour"],
  "modification_type": "replace_activity",
  "modification_details": "Replace afternoon Seine River Cruise with a French Pastry & Macaron Workshop."
}
```

#### Response (200 OK)
```json
{
  "request_id": "7a8b9c0d-1e2f-3a4b-5c6d-7e8f9a0b1c2d",
  "trip_id": "trip-001",
  "modified_itinerary": [
    {
      "day_number": 1,
      "date": "2025-07-01",
      "morning": {
        "activity": "Louvre Museum Tour",
        "location": "Rue de Rivoli",
        "description": "Guided visit",
        "estimated_duration_hours": 3.0,
        "estimated_cost": 120.0
      },
      "afternoon": {
        "activity": "French Pastry & Macaron Workshop",
        "location": "Le Marais",
        "description": "Hands-on culinary class preparing authentic Parisian macarons.",
        "estimated_duration_hours": 2.5,
        "estimated_cost": 140.0
      },
      "evening": {
        "activity": "Dinner at Montmartre",
        "location": "Montmartre",
        "description": "Bistro dinner",
        "estimated_duration_hours": 3.0,
        "estimated_cost": 200.0
      },
      "daily_estimated_cost": 460.0
    }
  ],
  "changes_made": [
    {
      "day_number": 1,
      "time_slot": "afternoon",
      "original_activity": "Seine River Cruise",
      "new_activity": "French Pastry & Macaron Workshop",
      "reason": "Replaced scenic cruise with requested hands-on baking workshop."
    }
  ],
  "budget_summary": {
    "total_estimated_cost": 460.0,
    "per_person_cost": 115.0,
    "accommodation_total": 0.0,
    "transport_total": 69.0,
    "food_total": 161.0,
    "activity_total": 184.0,
    "miscellaneous_total": 46.0,
    "budget_status": "within_budget",
    "budget_difference": 0.0
  },
  "new_conflicts": [],
  "preserved_locked_activities": ["Louvre Museum Tour"],
  "disclaimer": "Modifications applied successfully. Locked activities were preserved intact.",
  "assumptions": ["Workshop spaces available for party of 4."],
  "generated_at": "2026-11-29T22:30:00Z"
}
```

---

## 12. Error Response Format

All error responses across the service follow a standard envelope format:

```json
{
  "error": {
    "code": "INVALID_REQUEST",
    "message": "start_date (2025-06-15) cannot be after end_date (2025-06-01)",
    "request_id": "3c8474d2-f67f-4424-9b25-1e3c23a73df6"
  }
}
```

### Application Error Codes

| HTTP Status | Error Code | Description |
| :---: | :--- | :--- |
| **401** | `UNAUTHORIZED` | Missing or empty `X-Internal-API-Key` header |
| **403** | `FORBIDDEN` | Provided `X-Internal-API-Key` does not match configured secret |
| **422** | `INVALID_REQUEST` | Pydantic schema validation failure or invalid parameter bounds |
| **422** | `VALIDATION_ERROR` | Service-level business rule or parameter validation failed |
| **422** | `INSUFFICIENT_DATA` | Input payload lacks sufficient details for AI planning |
| **429** | `RATE_LIMITED` | Google Gemini API quota or rate limit exceeded |
| **502** | `AI_SERVICE_ERROR` | Upstream failure or unrecoverable error from Google Gemini API |
| **502** | `INVALID_AI_RESPONSE`| Gemini response could not be validated into expected Pydantic schema |
| **504** | `AI_TIMEOUT` | Gemini request timed out beyond configured `GEMINI_TIMEOUT_MS` |
| **500** | `INTERNAL_ERROR` | Unhandled internal runtime exception |

---

## 13. Testing

The test suite is built with **pytest** and tests all endpoints with 100% mocked dependencies so **no Gemini API key is needed** to run standard tests.

### Run All Unit and Contract Tests
```bash
pytest
```

### Run Tests with Verbose Output
```bash
pytest -v
```

### Run Specific Test Suites
```bash
pytest tests/test_health.py
pytest tests/test_preferences.py
pytest tests/test_recommendations.py
pytest tests/test_itinerary.py
pytest tests/test_conflicts.py
pytest tests/test_budget.py
pytest tests/test_modification.py
pytest tests/test_validation.py
pytest tests/test_calculations.py
```

### Generate Test Coverage Report
```bash
pytest --cov=app --cov-report=term-missing
```

### Run Live Gemini Integration Tests
Integration tests make real network calls to Google Gemini and are automatically skipped unless a valid `GEMINI_API_KEY` is provided:

```bash
GEMINI_API_KEY="AIzaSy..." pytest tests/test_integration.py -v
```

---

## 14. Spring Boot Integration Guide

The TripSync AI service is designed to be consumed by the Java Spring Boot backend. Below are integration patterns using `RestClient` (Spring Boot 3.2+) and `WebClient`.

### 14.1 Configuration (application.yml)
```yaml
tripsync:
  ai-service:
    base-url: ${AI_SERVICE_URL:http://localhost:8000}
    internal-key: ${INTERNAL_API_KEY:test-internal-key}
    read-timeout-seconds: 65
```

### 14.2 Spring Boot Client with RestClient (Java 21+)
```java
package com.tripsync.backend.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import java.util.UUID;

@Service
public class TripSyncAiClient {

    private final RestClient restClient;
    private final String internalApiKey;

    public TripSyncAiClient(
            RestClient.Builder restClientBuilder,
            @Value("${tripsync.ai-service.base-url}") String baseUrl,
            @Value("${tripsync.ai-service.internal-key}") String internalApiKey) {
        this.internalApiKey = internalApiKey;
        this.restClient = restClientBuilder
                .baseUrl(baseUrl)
                .defaultHeader("X-Internal-API-Key", internalApiKey)
                .defaultHeader("Content-Type", MediaType.APPLICATION_JSON_VALUE)
                .build();
    }

    public PreferenceAnalysisResponseDto analyzePreferences(PreferenceAnalysisRequestDto request) {
        String correlationId = UUID.randomUUID().toString();
        return restClient.post()
                .uri("/ai/analyze-preferences")
                .header("X-Request-ID", correlationId)
                .body(request)
                .retrieve()
                .body(PreferenceAnalysisResponseDto.class);
    }

    public ItineraryResponseDto generateItinerary(ItineraryRequestDto request) {
        String correlationId = UUID.randomUUID().toString();
        return restClient.post()
                .uri("/ai/generate-itinerary")
                .header("X-Request-ID", correlationId)
                .body(request)
                .retrieve()
                .body(ItineraryResponseDto.class);
    }
}
```

### 14.3 Error Handling in Spring Boot
When the AI service returns 4xx or 5xx, Spring's `RestClient` throws `RestClientResponseException`. You can extract the `error.code` and `error.message` directly:

```java
try {
    return aiClient.generateItinerary(requestDto);
} catch (RestClientResponseException ex) {
    String responseBody = ex.getResponseBodyAsString();
    log.error("AI service failure [HTTP {}]: {}", ex.getStatusCode(), responseBody);
    throw new ExternalServiceException("Failed to generate trip itinerary: " + ex.getMessage());
}
```

---

## 15. Security

1. **Header Authentication:** Every endpoint except `/health` validates the `X-Internal-API-Key` header against `settings.INTERNAL_API_KEY`.
2. **Timing-Attack Resistance:** The key comparison uses Python's standard `hmac.compare_digest` to prevent timing attacks.
3. **Secret Masking:** Keys are stored using Pydantic's `SecretStr` so they are never printed in plaintext in logs, traces, or debug outputs.
4. **Network Isolation:** In production Kubernetes or Docker networks, the AI service should be placed in an internal private subnet accessible only from backend worker nodes.

---

## 16. Known Limitations

- **Advisory Pricing Estimates:** Cost estimates provided by Gemini reflect general training knowledge and seasonal heuristics. They do not constitute real-time booking quotes or flight rates.
- **No Live Inventory Check:** The service does not directly query live GDS (Global Distribution Systems) or live hotel booking engines.
- **Synchronous Generation Window:** Generative tasks require between 3 to 15 seconds depending on itinerary complexity. Callers should configure HTTP timeouts of at least 60 seconds.

---

## 17. Future Improvements

- **Redis Caching:** Cache destination recommendations and recurring attractions for common city pairs.
- **Asynchronous Task Polling / Webhooks:** Provide job queuing (`POST /ai/jobs/...`) with webhook notifications for long-duration requests.
- **Flight & Hotel API Enrichment:** Integrate Google Places and Amadeus APIs to enrich Gemini itineraries with verified live booking links.
- **Multilingual Support:** Accept requests and generate itineraries in Spanish, French, German, Japanese, and Mandarin.

---

## 18. License

This project is licensed under the MIT License. See [LICENSE](LICENSE) for details.
