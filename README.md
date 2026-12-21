<div align="center">

<img src="eventeria_symbol.png" alt="Eventeria symbol" width="120">

# **Eventeria**

**Discover events, book tickets without overselling, and follow sales live.**

[![CI](https://github.com/xenkrypt/Eventeria/actions/workflows/ci.yml/badge.svg)](https://github.com/xenkrypt/Eventeria/actions/workflows/ci.yml)
![Java](https://img.shields.io/badge/Java-21-orange)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-3.5.16-6DB33F)
![React](https://img.shields.io/badge/React-18-61DAFB)
![TypeScript](https://img.shields.io/badge/TypeScript-6-3178C6)
![Vite](https://img.shields.io/badge/Vite-8-646CFF)
![Tailwind CSS](https://img.shields.io/badge/Tailwind_CSS-4-06B6D4)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16-4169E1)
![Kafka](https://img.shields.io/badge/Kafka-4.4-231F20)
![Docker](https://img.shields.io/badge/Docker-Compose-2496ED)

</div>

## Overview

Eventeria is an event ticketing platform. Organizers publish events and track sales, attendees reserve and book tickets, and a Kafka pipeline keeps notifications and analytics in step with every booking.

- **Attendees** browse and filter upcoming events, hold tickets while checking out, receive a digital ticket with a QR code, cancel before the cutoff, and get in-app notifications.
- **Organizers** create events with poster uploads, save drafts and publish them, and follow tickets sold, revenue, cancellations and recent bookings on a dashboard.

<p align="center">
  <img src="docs/screenshots/welcome.jpg" alt="Welcome page" width="49%">
  <img src="docs/screenshots/events.jpg" alt="Event discovery" width="49%">
  <img src="docs/screenshots/dashboard.jpg" alt="Organizer dashboard" width="49%">
  <img src="docs/screenshots/analytics.jpg" alt="Event analytics" width="49%">
</p>

## Architecture

```mermaid
flowchart LR
    UI[React app] -->|REST| API[Spring Boot API]
    API --> DB[(PostgreSQL)]
    DB -.->|outbox rows| OUT[Outbox publisher]
    OUT --> K{{Kafka}}
    K --> N[Notification consumer]
    K --> A[Analytics consumer]
    N --> DB
    A --> DB
```

The API writes to PostgreSQL only; the outbox publisher relays booking events to Kafka, and two independent consumer groups build notifications and sales statistics.

## How a booking works

```mermaid
sequenceDiagram
    actor U as Attendee
    participant API
    participant DB as PostgreSQL
    participant K as Kafka
    participant C as Consumers
    U->>API: Reserve (Idempotency-Key)
    API->>DB: Lock inventory row, hold tickets
    API-->>U: 201, hold expires in 5 min
    U->>API: Confirm
    API->>DB: Booking + outbox row, one transaction
    API-->>U: 201, ticket
    API->>K: Outbox publisher sends event
    K->>C: Deliver event
    C->>DB: Notification and sales stats, skipping duplicates
```

## Key design decisions

- **Row-level locking:** reserving tickets locks the event's inventory row, so concurrent buyers can never oversell.
- **Idempotency keys:** a retried reservation with the same `Idempotency-Key` returns the original result instead of holding tickets twice.
- **Expiring holds:** unconfirmed reservations are released by a scheduled job, which returns the tickets to the pool.
- **Transactional outbox:** the booking and its outbox row commit together, so an event is published if and only if the booking exists.
- **Idempotent consumers:** every message is recorded per consumer, so redelivery never creates a second notification or counts a sale twice. Failures go to a dead-letter topic.
- **Read-model analytics:** dashboards read pre-aggregated tables fed from Kafka, so sales figures may lag by a few seconds; remaining tickets are always live.

## Tech stack

| Layer | Technology |
| --- | --- |
| Frontend | React 18, TypeScript, Vite, Tailwind CSS, shadcn/ui, TanStack Query, Recharts |
| Backend | Java 21, Spring Boot 3.5, Spring Security with JWT, Spring Data JPA, Flyway |
| Data | PostgreSQL 16 |
| Messaging | Apache Kafka 4.4 |
| Tooling | Docker Compose, nginx, Testcontainers, k6, GitHub Actions |

## Getting started

Prerequisite: Docker with Compose.

```bash
docker compose up --build
```

| Service | URL |
| --- | --- |
| App | http://localhost:3000 |
| API | http://localhost:8080 |
| Health | http://localhost:8080/actuator/health |

The defaults need no configuration. Copy `.env.example` to `.env` to change ports, credentials or the JWT secret.

### Demo data

Seeding is off by default and idempotent. Enable it to create 2 organizers, 5 attendees, 11 published events (one sold out), 2 drafts and 39 bookings, 6 of them cancelled:

```bash
APP_SEED_ENABLED=true docker compose up --build
```

On PowerShell, set `$env:APP_SEED_ENABLED = 'true'` first. All demo accounts use the password `demo12345`.

- Organizers: `olivia@demo.eventeria`, `omar@demo.eventeria`
- Attendees: `asha@demo.eventeria`, `arjun@demo.eventeria`, `aisha@demo.eventeria`, `ayaan@demo.eventeria`, `anika@demo.eventeria`

### Local development

Needs JDK 21, Maven and Node 22.

```bash
docker compose up -d postgres kafka
cd backend && mvn spring-boot:run
cd frontend && npm install && npm run dev
```

The dev server runs at http://localhost:5173 and proxies `/api` and `/uploads` to the backend.

### Tests and checks

```bash
cd backend && mvn verify
cd frontend && npm run lint && npm run build
```

Backend integration tests start PostgreSQL and Kafka through Testcontainers, so Docker must be running.

### Load test

`load-tests/reserve-concurrency.js` creates a published event with 100 tickets and 500 attendees, then has all 500 reserve one ticket at the same moment. It passes only if exactly 100 requests return 201, 400 return 409, none return 5xx, and the event ends with 0 tickets available. With the stack running:

```bash
docker run --rm --network eventeria_default -e BASE_URL=http://backend:8080 -v "$PWD/load-tests:/scripts:ro" grafana/k6:1.3.0 run /scripts/reserve-concurrency.js
```

Add `-e USERS=30 -e TICKETS=10` for a quick scaled-down run.

## Project structure

```
backend/        Spring Boot API, Flyway migrations, tests
frontend/       React app and nginx config
load-tests/     k6 concurrency test
docs/           README screenshots
.github/        CI workflow
docker-compose.yml
```
