# Healthcare Appointment Platform

A polyglot, event-driven appointment booking system: Spring Boot API + Python worker + React UI, glued together with RabbitMQ and PostgreSQL.

**Highlights**

- Transactional outbox pattern → no lost or phantom events even under broker failure.
- DB-level double-booking guarantee via a partial unique index + pessimistic locking.
- HMAC-signed worker callback (constant-time compare) for service-to-service trust without a second JWT.
- Tiered cancellation refund policy (100% / 50% / 0%) driven by `application.yml`, auditable in the payments table.
- Self-healing slot inventory — `@Scheduled` refiller batches new slots via a single `INSERT ... ON CONFLICT DO NOTHING` round-trip.
- `docker compose up --build` brings up the full system: Postgres + RabbitMQ + Spring API + Python worker + Vite UI.

## Architecture

```
┌────────────┐   HTTPS/JWT    ┌──────────────────────┐    SQL     ┌────────────┐
│ React UI   │ ─────────────▶ │ Spring Boot API      │ ─────────▶ │ PostgreSQL │
│ (Vite)     │ ◀── JSON ───── │ auth, booking, slots │ ◀───────── │            │
└────────────┘                └──────────┬───────────┘                  ▲
                                          │ AMQP publish (outbox)        │
                                          ▼                              │
                                  ┌───────────────┐                      │
                                  │   RabbitMQ    │                      │
                                  └───────┬───────┘                      │ status
                                          │ consume                      │ writeback
                                          ▼                              │
                                  ┌───────────────┐  HMAC-signed         │
                                  │ Python worker │ ─────────────────────┘
                                  │ (notify+ack)  │
                                  └───────────────┘
```

### Key design choices
- **Transactional outbox** — Spring writes the appointment + outbox row in the same transaction; a `@Scheduled` publisher drains it. The broker never sees an event for a rolled-back booking.
- **Hard concurrency guarantee** — partial unique index `(doctor_id, slot_start) WHERE status <> 'CANCELLED'` makes double-booking impossible at the DB layer, plus pessimistic lock on the slot row to keep capacity accounting honest.
- **HMAC-signed worker callback** — `/internal/appointments/{id}/status` is HTTP, not behind JWT, but every body is signed with a shared secret. Constant-time comparison.
- **Dead-letter queue** — worker `nack(requeue=false)` routes poisoned messages to `appointments.events.dlq` instead of redelivery-looping.
- **Flyway** for schema (`V1__init.sql`, `V2__seed.sql`); Hibernate runs `ddl-auto=validate`.
- **JWT** issued by Spring Security 6 filter chain; bcrypt for passwords.

## Quick start (Docker)

```bash
# Build and run everything
docker compose up --build

# Once healthy:
open http://localhost:5173            # UI
open http://localhost:8080/swagger-ui.html   # API docs
open http://localhost:15672           # RabbitMQ (guest/guest)
```

## Quick start (local dev — no Docker)

Start Postgres + RabbitMQ via compose, then run the API and worker on the host:

```bash
docker compose up -d postgres rabbitmq

# API
./mvnw spring-boot:run

# Worker
cd worker && pip install -r requirements.txt && python -m app.main

# UI
cd web && npm install && npm run dev
```

## API surface

| Method | Path | Auth | Purpose |
|--------|------|------|---------|
| POST   | `/api/auth/register` | – | Create account |
| POST   | `/api/auth/login` | – | Get JWT |
| GET    | `/api/auth/me` | JWT | Current user |
| GET    | `/api/slots?doctorId=&from=&to=` | JWT | List available slots |
| POST   | `/api/appointments` | JWT | Book `{ slotId, notes? }` |
| GET    | `/api/appointments` | JWT | List my appointments |
| GET    | `/api/appointments/{id}` | JWT | Fetch one |
| GET    | `/api/appointments/{id}/history` | JWT | Status timeline |
| DELETE | `/api/appointments/{id}` | JWT | Cancel |
| PATCH  | `/internal/appointments/{id}/status` | HMAC | Worker callback |

Full schema: `/v3/api-docs`, interactive UI: `/swagger-ui.html`.

## Status lifecycle

```
PENDING_NOTIFICATION ──▶ CONFIRMED   (worker delivered notification)
        │
        ├──▶ FAILED     (worker error; routed to DLQ)
        │
        └──▶ CANCELLED  (user)
```

A late `CONFIRMED` from the worker will not overwrite a user `CANCELLED` — see `AppointmentService.updateStatus`.

## Repository layout

```
.
├── pom.xml                          Spring Boot 3.3.5, Java 21
├── Dockerfile                       Multi-stage build for the API
├── docker-compose.yml               Postgres, RabbitMQ, api, worker, web
├── src/main/java/com/healthcare/appointments/
│   ├── AppointmentsApiApplication.java
│   ├── config/      SecurityConfig, RabbitConfig, OpenApiConfig
│   ├── auth/        JwtService, JwtAuthFilter, AuthService, AuthController
│   ├── user/        User, UserRepository
│   ├── doctor/      Doctor, DoctorRepository
│   ├── slot/        AvailabilitySlot, repo, SlotController
│   ├── appointment/ Appointment, History, Service, Controller, DTOs
│   ├── outbox/      OutboxEntry, OutboxPublisher (@Scheduled)
│   ├── notification/ HmacVerifier, InternalStatusController
│   └── common/      ApiException, GlobalExceptionHandler, IdempotencyKey
├── src/main/resources/
│   ├── application.yml, application-dev.yml, application-docker.yml
│   └── db/migration/  V1__init.sql, V2__seed.sql
├── worker/                          Python consumer
│   ├── app/  main.py, schemas.py, notifier.py, api_client.py, settings.py
│   ├── requirements.txt
│   └── Dockerfile
├── web/                             React + Vite UI
└── events/                          Shared event JSON schemas
```

## Configuration

Override via env vars (see `application*.yml`):

| Var | Default | Notes |
|-----|---------|-------|
| `SPRING_PROFILES_ACTIVE` | `dev` | `docker` in compose |
| `JWT_SECRET` | dev placeholder | Must be ≥32 bytes in prod |
| `WORKER_HMAC_SECRET` | dev placeholder | Must match worker |
| `SPRING_DATASOURCE_URL` | `jdbc:postgresql://localhost:5432/appts` | |
| `SPRING_RABBITMQ_HOST` | `localhost` | |

## Tests

```bash
./mvnw test
```

Integration tests use Testcontainers (Postgres + RabbitMQ) so they exercise the real outbox → broker → DB round trip.

## Cleanup note

The old `src/main/java/healthCare/healthcare/appointment/platform/` package from the Spring Initializr seed has been superseded by `com/healthcare/appointments/`. Delete the old directory before building:

```bash
rm -rf src/main/java/healthCare src/test/java/healthCare
```
