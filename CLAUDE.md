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

### Core Domain Model

- **Brand**: Exhibition brands identified by unique codes (used for QR access)
- **Activity**: Didactic games associated with brands (QUIZ, MATCH, DRAG_DROP, IMAGE_GUESS types). Configuration stored as JSON in `configJson` field
- **UserScore**: Visitor scores for activities, used for real-time leaderboards

### Key Services

- **GeminiImageService**: Integrates with Google Gemini API for AI image generation. Uses WebFlux for reactive calls with retry logic. Results cached by prompt hash
- **ActivityService**: Manages activities and scores, broadcasts leaderboard updates via WebSocket
- **LeaderboardWebSocketService**: Pushes real-time leaderboard updates to connected clients

### WebSocket

STOMP over SockJS endpoint at `/ws`:
- Subscribe to `/topic/leaderboard/{brandCode}` for real-time ranking updates
- Messages sent via `/app` prefix

### API Endpoints

All REST endpoints under `/api`:
- `/api/images/generate` - AI image generation (sync and async variants)
- `/api/activities/brand/{brandCode}` - Activities by brand
- `/api/activities/score` - Submit scores
- `/api/activities/leaderboard/{brandCode}` - Leaderboard

### Database

- Development: H2 in-memory (console at `/h2-console`)
- Production: PostgreSQL (configure via `spring.datasource` properties)
- JPA with Hibernate, schema auto-generated in dev (`ddl-auto: create-drop`)

### Documentation

Swagger UI at `/swagger-ui.html`, OpenAPI spec at `/api-docs`
