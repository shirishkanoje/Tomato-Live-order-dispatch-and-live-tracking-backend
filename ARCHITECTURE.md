# Tomato Live — System Architecture & Engineering Design

A production-oriented, high-concurrency food delivery dispatch and live tracking backend built with **Java 21 (Virtual Threads)**, **Spring Boot 4.1.x**, **MySQL 8.0 / PostgreSQL**, **Redis GEO**, and **Server-Sent Events (SSE)**.

Every layer is engineered for **zero double-assignments, strict idempotency, defense-in-depth security, and graceful failure recovery** without unnecessary infrastructure bloat.

------------------------------------------------------------------------------------------------

## 1. High-Level System Architecture

                     ┌────────────────────────────────────┐
                     │         Clients / Simulator        │
                     │   Customer │ Restaurant │ Rider    │   
                     └─────────────────┬──────────────────┘
                                       │ HTTPS / Bearer JWT
                                        / SSE
                     ┌────────────────────────────────────┐
                     │           Nginx Reverse Proxy      │
                     │  • TLS Termination                 │
                     │  • proxy_buffering off (SSE routes)│
                     └─────────────────┬──────────────────┘
                                       │
                                       ▼
                     ┌────────────────────────────────────┐
                     │      Spring Security Chain         │
                     │  • CORS & Security Headers         │
                     │  • Stateless HS256 JWT Validation  │
                     │  • RateLimitFilter (per IP / user) │
                     │  • LoginAttemptGuard (anti-brute)  │
                     └─────────────────┬──────────────────┘
                                       │
                                       ▼
                     ┌────────────────────────────────────┐
                     │         REST Controllers           │
                     │   Auth │ Order │ Rider │ Payment   │
                     │   Support │ Admin │ Eval           │
                     └─────────────────┬──────────────────┘
                                       │
                                       ▼
                     ┌────────────────────────────────────┐
                     │           Service Layer            │
                     │  • Ownership & RBAC Enforcement    │
                     │  • Server-Side Pricing & FSM       │
                     │  • HMAC-SHA256 & Replay Guards     │
                     │  • Anti-Spoof & Geofence Checks    │
                     └────────┬─────────────────┬─────────┘
                              │            │
               ┌──────────────┘            └───────────────┐
               ▼                                           ▼
┌─────────────────────────────────┐                ┌─────────────────────────────────┐
│     Relational DB (MySQL/PG)    │                │          LocationStore          │
│  • users (@Version)             │                │  • In-Memory (local dev)        │
│  • orders (@Version, UNIQUE)    │                │  • Redis GEO (production)       │
│  • dispatch_jobs (Outbox Queue) │                │  • 60-second online TTL window  │
│  • dispatch_offers              │                └──────────────┬──────────────────┘
│  • payment_events (Replay DB)   │                               │
│  • fraud_alerts                 │                               ▼
│  • audit_logs (REQUIRES_NEW)    │                ┌─────────────────────────────────┐
└────────────────┬────────────────┘                │        TrackingService          │
                 │                                 │  • SSE Emitters (order & rider) │
                 ▼                                 │  • 15s Keep-Alive Heartbeats    │
┌─────────────────────────────────┐                └─────────────────────────────────┘
│         DispatchWorker          │
│  @Scheduled (500ms loop)        │
│  • Polls due dispatch_jobs      │
│  • Finds nearest online rider   │
│  • Exponential Backoff (2^n s)  │
│  • Dead-Letter Queue (5 retries)│
└─────────────────────────────────┘.............................................................
------------------------------------------------------------------------------------------------

## 2. Layered Package Structure

```text
com.tomato.live
├── config/          # Java-based Spring configs (Security, JWT, CORS, Redis, RateLimitFilter, OpenAPI)
├── controller/      # Thin HTTP/SSE controllers with @Valid & @PreAuthorize
├── dto/             # Immutable Java records / request-response DTOs (SNAKE_CASE JSON)
├── entity/          # JPA entities with @Version, indexes, and strict constraints
├── enums/           # Role, OrderStatus, OfferStatus, MenuItem (single source of truth)
├── exception/       # GlobalExceptionHandler & custom domain exceptions (zero stack-trace leaks)
├── repository/      # Spring Data JPA repos with PESSIMISTIC_WRITE & atomic JPQL updates
├── security/        # CurrentUser helper, LoginAttemptGuard, HMAC verifier
├── service/         # Clean business interfaces
├── service/impl/    # Transactional service implementations
└── worker/          # Background DispatchWorker (retry, backoff, DLQ)
```

------------------------------------------------------------------------------------------------

## 3. Data Model & Integrity Constraints

| Table | Purpose | Primary / Unique Keys | Concurrency & Performance Indexes |
|-------------------|--------------------------------------------------------------------|--------------------------------------------------|--------------------------------------------------------------------------------------------------------------|
| `users` | Customers, restaurants, riders, admins | `PK(id)`, `UNIQUE(email)` | `@Version` optimistic lock, `capacity`, `active_orders` |
| `orders` | Order lifecycle, total, drop coords, payment status | `PK(id)`, `UNIQUE(customer_id, idempotency_key)` | `@Version`, `INDEX(rider_id, status)`, `INDEX(status, created_at)` |
| `dispatch_jobs` | Transactional outbox for `READY` orders awaiting dispatch | `PK(order_id)` | `INDEX(failed, next_run_at)`, `attempts`, `failed` (DLQ flag), `last_error` (`VARCHAR(300)` safe truncation) |
| `dispatch_offers` | Time-bounded rider offers (`30s` default) | `AUTO_INCREMENT PK(id)` | `@Enumerated(STRING) status`, `INDEX(order_id)`, `INDEX(rider_id, status)` |
| `payment_events` | Processed payment webhook IDs (replay protection) | `PK(event_id)` | O(1) duplicate detection on webhook retries |
| `fraud_alerts` | Security telemetry (bad signatures, replays, GPS spoofs, velocity) | `PK(id)` | `type`, `user_id`, `created_at` |
| `audit_logs` | Immutable audit trail for auth & critical actions | `PK(id)` | `INDEX(user_id, created_at)`, persisted in `REQUIRES_NEW` tx |

------------------------------------------------------------------------------------------------

## 4. Core Engineering Flows

### A. Order State Machine (Strict Transitions)
Every status update is validated server-side via `OrderStatus.canMoveTo(next)`—invalid jumps (e.g., `PLACED` → `DELIVERED`) are rejected immediately with `409 INVALID_STATE`:

```text
PLACED ──► ACCEPTED ──► READY ──► PICKED_UP ──► DELIVERED
   │           │          │
   └───────────┴──────────┴──► CANCELLED
```

### B. Race-Free Dispatch & Double-Assignment Prevention
When a rider calls `POST /api/riders/{id}/offers/{offerId}/accept`, all checks happen inside **one atomic database transaction**:
1. **Row Lock:** Lock the order row using `PESSIMISTIC_WRITE` (`SELECT ... FOR UPDATE`).
2. **Guard Checks:** Verify `offer.status == PENDING`, `offer.expiresAt > Instant.now()`, and `order.riderId == null`.
3. **Atomic Capacity Increment:** Execute conditional update on the rider row:
   ```sql
   UPDATE users
   SET active_orders = active_orders + 1
   WHERE id = :riderId AND active_orders < capacity;
   ```
4. **Rollback on Conflict:** If affected rows = `0`, throw `409 AT_CAPACITY` and roll back the entire transaction—preventing over-assignment even when 50 riders click Accept in the same millisecond.

### C. Durable Dispatch Worker (Exponential Backoff + DLQ)
- Moving an order to `READY` inserts a `dispatch_jobs` row in the **same DB transaction** (outbox pattern—never loses an order if the server crashes).
- `DispatchWorker` polls due jobs every `500ms`, finds the nearest online rider within radius (using `LocationStore`), and emits a time-bounded offer.
- **Fault Tolerance:**
  - On exception: `attempts++`, safely truncate `last_error` to `300` chars (prevents MySQL `Data truncation` crashes), and schedule next retry with exponential backoff (`2^attempts` seconds: `2s → 4s → 8s → 16s`).
  - After **5 failed attempts**: mark `failed = true` (Dead-Letter Queue), log an error, and expose to admins via `GET /api/admin/dlq`.

### D. Idempotent Order Creation
- Clients must pass an `Idempotency-Key` header on `POST /api/orders`.
- Server computes a **SHA-256 hash** of the normalized payload and stores `(customer_id, idempotency_key, payload_hash)`.
- **Same key + same payload:** returns `200 OK` with the existing order (no duplicate order/charge).
- **Same key + different payload:** logs `IDEMPOTENCY_MISUSE` fraud alert and returns `409 IDEMPOTENCY_CONFLICT`.

------------------------------------------------------------------------------------------------

## 5. Security Defense-in-Depth

| Threat | Mitigation Implemented |
|---|---|
| **Unauthorized Access & IDOR** | Stateless HS256 JWT (12h expiry) + `@PreAuthorize` RBAC + strict ownership checks (`OrderServiceImpl.visible()` & `CurrentUser.id(jwt) == pathId`) |
| **Brute-Force Login** | `LoginAttemptGuard` locks account/IP after 5 failed logins for 5 minutes (`429 LOCKED`) |
| **Forged / Replayed Webhooks** | Raw-body HMAC-SHA256 verification using constant-time `MessageDigest.isEqual`, ±300s timestamp window, `payment_events` replay deduplication, and exact order total check |
| **GPS Spoofing & Fake Delivery** | Rejects rider location jumps exceeding `200 km/h` (`422 GPS_REJECTED` + `GPS_SPOOF` alert); optional `GEOFENCE_METERS` verification on `DELIVERED` |
| **Price Tampering** | Client sends only `item_code` and `quantity`; prices are calculated strictly server-side from `MenuItem` enum |
| **Hallucinated AI Support** | Order IDs are verified against the authenticated user before calling the LLM; model can only read from `get_order_facts`, with deterministic rule fallback if unconfigured |
| **Secrets & Data Leakage** | Zero hardcoded credentials in VCS (`.env.example` + git-ignored `secrets.properties`); `GlobalExceptionHandler` masks internal stack traces |

------------------------------------------------------------------------------------------------

## 6. Production Readiness Checklist

- [x] **Java 21 Virtual Threads** enabled for high-throughput, non-blocking I/O handling.
- [x] **Graceful Shutdown** configured to drain active HTTP/SSE requests and background jobs cleanly.
- [x] **UTC Consistency** across JVM (`Instant.now()`) and JDBC (`serverTimezone=UTC`) to eliminate timezone drift.
- [x] **Response Compression** enabled for JSON payloads.
- [x] **Native VPS Ready** — runs cleanly via `systemd` + Nginx (zero Docker overhead required).
- [x] **Health & OpenAPI Probes** exposed at `/health` and `/docs` for uptime monitors and automated testing.

------------------------------------------------------------------------------------------------


## 7. Architectural Trade-Offs & Scaling Roadmap

| Current Decision | Why We Chose It | Trade-Off | Next Step at 10x–100x Scale |
|---|---|---|---|
| **DB-backed `dispatch_jobs` queue** | Zero extra broker needed; atomic with `orders` in one transaction | Polling adds light periodic DB read load | Migrate to Kafka, RabbitMQ, or Redis Streams |
| **In-memory Rate Limit & SSE** | Ultra-low latency & zero dependencies on a single VPS node | State is local to one JVM instance | Use Redis sliding-window rate limits + Redis Pub/Sub for SSE fan-out |
| **Pluggable `LocationStore`** | Runs locally without Redis (`memory`) and scales in prod (`redis` GEO) | Single Redis key handles all riders | Shard GEO keys by city/zone (`riders:geo:{zone}`) |
| **Stateless JWT (12h, no revoke)** | Fast verification with zero DB lookup per request | Tokens remain valid until expiry | Add short-lived access tokens + refresh rotation & Redis blocklist |
| **SSE over WebSockets** | Unidirectional live tracking works cleanly over HTTP/Nginx with auto-reconnect | No native bidirectional binary framing | Add FCM / APNs for background mobile push notifications |