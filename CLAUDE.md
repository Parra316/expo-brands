# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Build and Run Commands

```bash
# Run application (development)
./mvnw spring-boot:run

# Build project
./mvnw clean package

# Run tests
./mvnw test

# Run single test class
./mvnw test -Dtest=ClassName

# Run single test method
./mvnw test -Dtest=ClassName#methodName
```

## Environment Setup

Required environment variable:
```bash
export GEMINI_API_KEY=your-gemini-api-key
```

Optional: Redis on localhost:6379 for caching (falls back gracefully if unavailable)

## Architecture Overview

This is a Spring Boot 3.2 API (Java 21) for brand exhibitions with AI image generation and gamified activities.

## Project Structure

```
src/main/java/com/expobrands/
├── ExpoBrandsApplication.java    # Main entry point
├── config/                       # Spring configurations
├── controller/                   # REST API endpoints
├── domain/                       # Core business entities
│   ├── entity/                   # JPA entities
│   └── enums/                    # Enumeration types
├── dto/                          # Data Transfer Objects
│   ├── activity/                 # Activity-related DTOs
│   └── image/                    # Image generation DTOs
├── exception/                    # Custom exceptions and handlers
├── repository/                   # Data access layer (JPA)
└── service/                      # Business logic layer
```

---

## Detailed Package Descriptions

### `domain/` - Core Business Model

Contains the core business entities that represent the application's data model. This layer is independent of frameworks and represents the "heart" of the application.

#### `domain/entity/` - JPA Entities

| Entity | Table | Description |
|--------|-------|-------------|
| `Brand` | `brands` | Exhibition brands with unique codes for QR access. Has one-to-many relationship with activities. |
| `Activity` | `activities` | Didactic games belonging to a brand. Stores game configuration as JSON in `configJson` field. |
| `UserScore` | `user_scores` | Records visitor scores for completed activities. Used for leaderboard rankings. |

**Key relationships:**
- `Brand` 1:N `Activity` - A brand has multiple activities
- `Activity` 1:N `UserScore` - An activity has multiple user scores

#### `domain/enums/` - Enumeration Types

| Enum | Values | Description |
|------|--------|-------------|
| `ActivityType` | `QUIZ`, `MATCH`, `DRAG_DROP`, `IMAGE_GUESS`, `WORD_SEARCH`, `MEMORY` | Types of interactive games available |

---

### `dto/` - Data Transfer Objects

DTOs are used to transfer data between layers and to/from the API. They decouple the internal domain model from the external API contract.

#### `dto/activity/` - Activity DTOs

| DTO | Purpose |
|-----|---------|
| `ActivityResponse` | Summary view of an activity (list endpoint) |
| `ActivityDetailResponse` | Full activity details including `configJson` |
| `ScoreSubmitRequest` | Request payload for submitting a score |
| `ScoreResponse` | Response after submitting a score (includes ranking position) |
| `LeaderboardEntry` | Single entry in the leaderboard |
| `LeaderboardResponse` | Full leaderboard with brand name and entries |

#### `dto/image/` - Image Generation DTOs

| DTO | Purpose |
|-----|---------|
| `ImageGenerationRequest` | Request with prompt, brandCode, and optional style |
| `ImageGenerationResponse` | Response with imageUrl, success status, and optional error |

---

### `repository/` - Data Access Layer

Spring Data JPA repositories that provide CRUD operations and custom queries for entities.

| Repository | Entity | Key Methods |
|------------|--------|-------------|
| `BrandRepository` | `Brand` | `findByCode(String)`, `existsByCode(String)` |
| `ActivityRepository` | `Activity` | `findByBrandAndActiveTrue(Brand)` |
| `UserScoreRepository` | `UserScore` | `findTopScoresByBrand(Long, Pageable)`, `countByActivityAndScoreGreaterThan(Activity, Integer)` |

---

### `service/` - Business Logic Layer

Contains the application's business logic. Services orchestrate operations between repositories, external APIs, and other services.

| Service | Responsibility |
|---------|----------------|
| `ActivityService` | Manages activities and scores. Retrieves activities by brand, submits scores, calculates rankings, and triggers leaderboard updates. |
| `GeminiImageService` | Integrates with Google Gemini API for AI image generation. Uses WebFlux for reactive HTTP calls with retry logic (exponential backoff for rate limits). |
| `ImageStorageService` | Handles local file storage for generated images. Saves base64 images as PNG files and serves them via URL. |
| `LeaderboardWebSocketService` | Broadcasts real-time leaderboard updates to connected WebSocket clients when scores change. |

---

### `controller/` - REST API Layer

Exposes REST endpoints and handles HTTP request/response mapping.

| Controller | Base Path | Endpoints |
|------------|-----------|-----------|
| `ActivityController` | `/api/activities` | `GET /brand/{brandCode}`, `GET /{activityId}`, `POST /score`, `GET /leaderboard/{brandCode}` |
| `ImageController` | `/api/images` | `POST /generate`, `POST /generate/async`, `GET /{brandCode}/{fileName}` |

---

### `config/` - Spring Configurations

| Configuration | Purpose |
|---------------|---------|
| `WebSocketConfig` | Configures STOMP over SockJS at `/ws` endpoint. Enables `/topic` for server-to-client and `/app` for client-to-server messaging. |
| `SecurityConfig` | Spring Security configuration (permits all endpoints in current setup). |
| `DataLoader` | Loads sample data on startup (only in non-prod profiles). Creates example brands and activities. |

---

### `exception/` - Exception Handling

| Class | Purpose |
|-------|---------|
| `GlobalExceptionHandler` | `@RestControllerAdvice` that catches all exceptions and returns standardized JSON error responses. |
| `ResourceNotFoundException` | Thrown when a requested entity (brand, activity) doesn't exist. Returns 404. |
| `ImageGenerationException` | Thrown when AI image generation fails. Returns 503. |
| `StorageException` | Thrown when file storage operations fail. Returns 500. |

---

## API Endpoints Summary

### Activities API

| Method | Endpoint | Description |
|--------|----------|-------------|
| `GET` | `/api/activities/brand/{brandCode}` | List all active activities for a brand |
| `GET` | `/api/activities/{activityId}` | Get activity details with configuration |
| `POST` | `/api/activities/score` | Submit a score for an activity |
| `GET` | `/api/activities/leaderboard/{brandCode}` | Get top scores for a brand |

### Images API

| Method | Endpoint | Description |
|--------|----------|-------------|
| `POST` | `/api/images/generate` | Generate image synchronously |
| `POST` | `/api/images/generate/async` | Generate image asynchronously |
| `GET` | `/api/images/{brandCode}/{fileName}` | Retrieve a generated image |

---

## WebSocket

STOMP over SockJS endpoint at `/ws`:
- Subscribe to `/topic/leaderboard/{brandCode}` for real-time ranking updates
- Messages sent via `/app` prefix

---

## Database

- **Development**: H2 in-memory (console at `/h2-console`)
- **Production**: PostgreSQL (configure via `spring.datasource` properties)
- JPA with Hibernate, schema auto-generated in dev (`ddl-auto: create-drop`)

---

## Documentation

- Swagger UI: `/swagger-ui.html`
- OpenAPI spec: `/api-docs`

---

## Gemini API Configuration

The application uses Google Gemini for AI image generation. Configuration in `application.yml`:

```yaml
gemini:
  api:
    key: ${GEMINI_API_KEY}
    base-url: https://generativelanguage.googleapis.com
    model: gemini-2.0-flash-exp  # Free tier model
    timeout: 60000
```

**Available models:**
- `gemini-2.0-flash-exp` - Free tier, experimental (10 RPM limit)
- `imagen-3.0-generate-002` - Paid tier, higher quality

The service includes automatic retry with exponential backoff for rate limit (429) errors.
