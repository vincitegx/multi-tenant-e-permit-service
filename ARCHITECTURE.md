# E-Permit System Architecture

## Overview

The E-Permit system is a multi-tenant Spring Boot microservice that handles permit applications for multiple government ministries. The system enforces strict data isolation between tenants while providing resilient payment processing and event-driven architecture.

## Multi-Tenancy Strategy

### Schema-Based Isolation
- **Implementation**: Hibernate's `multiTenancy: SCHEMA` configuration
- **Tenant Identification**: `X-Tenant-ID` HTTP header (required on all requests)
- **Supported Tenants**: `ministry_health`, `ministry_education`
- **Data Separation**: Each tenant has its own PostgreSQL schema (`ministry_health.permits`, `ministry_education.permits`)
- **Security**: Database-level isolation prevents cross-tenant data access

### Tenant Resolution Flow
1. `TenantFilter` (`@Order(HIGHEST_PRECEDENCE)`) intercepts every HTTP request
2. Validates `X-Tenant-ID` against `TenantRegistry` — returns `400` JSON error if missing or unknown
3. Sets tenant in `TenantContext` (ThreadLocal) and `MDC` for structured logging
4. `HeaderTenantIdentifierResolver` feeds the current tenant to Hibernate's `CurrentTenantIdentifierResolver`
5. All database operations automatically route to the correct schema
6. `TenantContext` and `MDC` are cleared in a `finally` block after the request completes

## API Layer

### DTOs
All endpoints return DTOs — entities are never serialized directly.

| DTO | Used by                               | Fields |
|---|---------------------------------------|---|
| `CreatePermitRequest` | `POST /api/permits` (request body)    | `applicantName` (required), `description` |
| `PermitResponse` | `POST /api/permits` (response)        | `id`, `applicantName`, `description` |
| `PermitSummaryResponse` | `GET /api/permits/summary` (response) | `id`, `applicantName`, `status`, `createdAt`, `payments` (list of `PaymentResponse`) |
| `PaymentResponse` | Nested inside `PermitSummaryResponse` | `id`, `transactionId`, `status`, `paidAt` |

Mapping is done manually via static `from(Entity)` factory methods on each DTO record — no mapping library is used.

### Endpoints

#### POST /api/permits
- Validates tenant header and request body
- Delegates to `PermitPaymentService` (orchestrator)
- Returns `201 Created` with `PermitResponse`

#### GET /api/permits/summary
- Returns all permits for the current tenant as `List<PermitSummaryResponse>`

## Service Layer and Transaction Boundaries

The payment call is intentionally kept **outside** the database transaction to avoid holding a DB connection open during a slow (3s+) external HTTP call.

```
PermitPaymentService.createPermit()       ← no @Transactional (orchestrator)
  └─ PaymentService.processPayment()      ← calls mock payment service, returns transient Payment
  └─ PermitService.createPermit(payment)  ← @Transactional opens HERE
       └─ payment.setPermit(permit)       ← FK wired on both sides
       └─ permit.getPayments().add(payment)
       └─ repository.save(permit)         ← CascadeType.ALL persists Payment in same tx
       └─ eventPublisher.publishEvent()   ← fires before tx commits
```

- `PaymentService` has no `@Transactional` and no repository. It returns a **transient** (unsaved) `Payment` object.
- `PermitService.createPermit` owns the transaction. It wires the bidirectional FK before saving so Hibernate can write the `permit_id` column.
- If the payment call fails, no DB transaction is ever opened and no permit row is written.

## Data Model

### Permit
- `id`, `applicantName`, `description`, `status` (`PermitStatus` enum), `createdAt`
- `@OneToMany(mappedBy="permit", cascade=ALL, orphanRemoval=true, fetch=LAZY)` → `List<Payment>`
- `@BatchSize(100)` on the collection to avoid N+1 queries

### Payment
- `id`, `transactionId`, `status` (`PaymentStatus` enum), `paidAt`
- `@ManyToOne(fetch=LAZY) @JoinColumn(name="permit_id")` → `Permit`

### Database Migrations (Flyway)
- `V1__create_permit_table.sql` — creates `permits` table
- `V2__create_payments_table.sql` — creates `payments` table with `permit_id BIGINT NOT NULL REFERENCES permits(id)`

Flyway runs per-tenant schema migration on startup via `MultiTenantConfig`.

## Resilience and Fault Tolerance

### Mock Payment Service
- **Technology**: Java (`HttpServer` from JDK, no framework)
- **Behavior**: Fixed 3-second delay, 30% random `503` errors
- **Response**: `{"status":"SUCCESS","transactionId":"TX-XXXXXX"}` on success
- **Logs**: `X-Tenant-ID` header on every `/pay` call

### Retry
- **Library**: Resilience4j
- **Scope**: `PaymentClient.callPayment` only
- **Max attempts**: 3, wait: 1s between retries
- **Retried exceptions**: `WebClientResponseException` (HTTP 5xx from mock) and `ConnectException` (network-level failure) — `RuntimeException` is explicitly excluded to prevent retrying the fallback's thrown `PaymentException`, which would cause `CallNotPermittedException`

### Circuit Breaker
- **Failure rate threshold**: 50%
- **Wait in open state**: 10 seconds
- **Sliding window**: 10 calls
- **Fallback**: `paymentFallback` throws `PaymentException`

### Error Handling
`GlobalExceptionHandler` maps exceptions to RFC 9457 `ProblemDetail` responses:

| Exception | HTTP Status                 |
|---|-----------------------------|
| `PaymentException` | `503 Service Unavailable`   |
| `MethodArgumentNotValidException` | `400 Bad Request`           |
| `Exception` (catch-all) | `500 Internal Server Error` |

## Event-Driven Architecture

- **Broker**: RabbitMQ with topic exchange
- **Exchange**: `permit.exchange`, **Queue**: `permit.created.queue`, **Routing key**: `permit.created`
- **Event**: `PermitCreatedEvent` (permitId, tenantId, applicantName) published inside the `@Transactional` boundary in `PermitService`
- **Converter**: Jackson JSON message converter

## Performance

### N+1 Prevention
- `Permit.payments` is `fetch=LAZY` with `@BatchSize(100)` and `default_batch_fetch_size: 100` in `application.yaml`
- In this model each permit has exactly one persisted payment (failed payments are never written to the DB), so N+1 is not a practical concern at current cardinality
- The batch-fetch configuration ensures that if the model evolves to support multiple payments per permit, Hibernate will load all payments across N permits in a single `IN (...)` query rather than N separate queries

### Connection Pool
- **HikariCP**: max pool size 10, min idle 5
- `open-in-view: false` — prevents lazy loading outside the transaction boundary

## Infrastructure

### Docker Services
| Service | Image | Port |
|---|---|---|
| `permit-service` | Spring Boot (eclipse-temurin:21-jre) | 8080 |
| `db` | postgres:16-alpine | 5432 |
| `rabbitmq` | rabbitmq:3.13-management | 5672, 15672 |
| `payment-mock` | eclipse-temurin:21-jre-alpine (two-stage build) | 8081 |

### Health Checks
- **db**: `pg_isready`
- **rabbitmq**: `rabbitmq-diagnostics ping`
- **payment-mock**: `wget -qO- http://localhost:8080/health` (Alpine-compatible)

### One-Command Startup
```bash
docker compose up
```
Services start in dependency order. Health checks gate the `permit-service` startup.
