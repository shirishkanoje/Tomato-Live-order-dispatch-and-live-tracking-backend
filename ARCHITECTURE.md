<div align="center">

<!-- Animated Typing Header -->
<img src="https://readme-typing-svg.demolab.com?font=Fira+Code&weight=700&size=26&duration=2800&pause=1000&color=3B82F6&center=true&vCenter=true&width=760&lines=Tomato+Live+%E2%80%94+System+Architecture+%F0%9F%8F%97%EF%B8%8F;High-Concurrency+Dispatch+%26+Live+Tracking;Java+25+%E2%80%A2+Spring+Boot+4.2+%E2%80%A2+PostgreSQL+%E2%80%A2+Redis+GEO" alt="Tomato Live Architecture" />

<br />

<!-- Color-Coded Live & Stack Badges -->
<p>
  <a href="https://tomato-live-order-dispatch-and-live-lp5z.onrender.com/docs">
    <img src="https://img.shields.io/badge/SWAGGER_UI-OPEN_DOCS_%F0%9F%93%96-FF6C37?style=for-the-badge&logo=swagger&logoColor=white" alt="Swagger UI" />
  </a>
  <a href="https://tomato-live-order-dispatch-and-live-lp5z.onrender.com/health">
    <img src="https://img.shields.io/badge/STATUS-LIVE_%F0%9F%9F%A2-2EA043?style=for-the-badge&logo=render&logoColor=white" alt="Live Status" />
  </a>
  <img src="https://img.shields.io/badge/Java_25-Virtual_Threads-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white" alt="Java 25" />
  <img src="https://img.shields.io/badge/Spring_Boot-4.2.x-6DB33F?style=for-the-badge&logo=springboot&logoColor=white" alt="Spring Boot" />
  <img src="https://img.shields.io/badge/PostgreSQL-Prisma-4169E1?style=for-the-badge&logo=postgresql&logoColor=white" alt="PostgreSQL" />
  <img src="https://img.shields.io/badge/Redis_%2F_Valkey-GEO_Store-DC382D?style=for-the-badge&logo=redis&logoColor=white" alt="Redis GEO" />
</p>

</div>

---

A production-oriented, high-concurrency food delivery dispatch and live tracking backend built with **Java 25 (Virtual Threads)**, **Spring Boot 4.2.x**, **PostgreSQL (Prisma)**, **Redis / Valkey GEO**, and **Server-Sent Events (SSE)**.

> **🔗 Live Deployment:** [`https://tomato-live-order-dispatch-and-live-lp5z.onrender.com`](https://tomato-live-order-dispatch-and-live-lp5z.onrender.com)  
> **👉 Swagger UI:** [`/docs`](https://tomato-live-order-dispatch-and-live-lp5z.onrender.com/docs) &nbsp;|&nbsp; **💓 Health Check:** [`/health`](https://tomato-live-order-dispatch-and-live-lp5z.onrender.com/health) &nbsp;|&nbsp; **📄 OpenAPI JSON:** [`/v3/api-docs`](https://tomato-live-order-dispatch-and-live-lp5z.onrender.com/v3/api-docs)  
> **⏳ Note:** Hosted on **Render Free Tier** — first request after inactivity may take 30–60 seconds to wake up (cold start due to free hosting tier, not application code).

---

## 1. System Architecture Diagrams

### A. High-Level Component Architecture

```text
                     ┌────────────────────────────────────┐
                     │         Clients / Simulator        │
                     │   Customer │ Restaurant │ Rider    │
                     └─────────────────┬──────────────────┘
                                       │ HTTPS / Bearer JWT / SSE
                                       ▼
                     ┌────────────────────────────────────┐
                     │     Render Edge / Reverse Proxy    │
                     │  • TLS Termination                 │
                     │  • SSE Streaming Support           │
                     └─────────────────┬──────────────────┘
                                       │
                                       ▼
                     ┌────────────────────────────────────┐
                     │      Spring Security Chain         │
                     │  • CORS & CSP Security Headers     │
                     │  • Stateless HS256 JWT Validation  │
                     │  • RateLimitFilter (per IP / user) │
                     │  • LoginAttemptGuard (anti-brute)  │
                     └─────────────────┬──────────────────┘
                                       │
                                       ▼
                     ┌────────────────────────────────────┐
                     │         REST Controllers           │
                     │   Auth │ Order │ Rider │ Payment   │
                     │   Support │ Admin │ Eval │ Docs    │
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
                              │                 │
               ┌──────────────┘                 └──────────────┐
               ▼                                               ▼
┌─────────────────────────────────┐             ┌─────────────────────────────────┐
│     PostgreSQL DB (Prisma)      │             │          LocationStore          │
│  • users (@Version)             │             │  • In-Memory (local dev)        │
│  • orders (@Version, UNIQUE)    │             │  • Redis / Valkey GEO (prod)    │
│  • dispatch_jobs (Outbox Queue) │             │  • 60-second online TTL window  │
│  • dispatch_offers              │             └──────────────┬──────────────────┘
│  • payment_events (Replay DB)   │                            │
│  • fraud_alerts                 │                            ▼
│  • audit_logs (REQUIRES_NEW)    │             ┌─────────────────────────────────┐
└────────────────┬────────────────┘             │        TrackingService          │
                 │                              │  • SSE Emitters (order & rider) │
                 ▼                              │  • 15s Keep-Alive Heartbeats    │
┌─────────────────────────────────┐             └─────────────────────────────────┘
│         DispatchWorker          │
│  @Scheduled (500ms loop)        │
│  • Polls due dispatch_jobs      │
│  • Finds nearest online rider   │
│  • Exponential Backoff (2^n s)  │
│  • Dead-Letter Queue (5 retries)│
└─────────────────────────────────┘
```

### B. Race-Free Dispatch Sequence Diagram

```text
Restaurant       OrderService        PostgreSQL        DispatchWorker       Rider A & B
    │                 │                  │                   │                   │
    │── READY ───────►│                  │                   │                   │
    │                 │── TX: update     │                   │                   │
    │                 │   order=READY    │                   │                   │
    │                 │   insert job ───►│                   │                   │
    │                 │                  │◄── poll (500ms) ──│                   │
    │                 │                  │                   │── emit offer ────►│ (30s TTL)
    │                 │                  │                   │                   │
    │                 │                  │◄── Accept (Both hit at same ms) ──────│
    │                 │                  │   SELECT ... FOR UPDATE (Pessimistic) │
    │                 │                  │   • Rider A wins lock                 │
    │                 │                  │   • active_orders < capacity (OK)     │
    │                 │                  │   • order.rider_id = A, COMMIT ──────►│ 200 OK
    │                 │                  │   • Rider B sees rider_id != null ───►│ 409 CONFLICT
```

---

## 2. Data Model & Integrity Constraints

### A. Entity-Relationship (ER) Overview

```text
users (1) ──────────< (N) orders          [customer_id, restaurant_id, rider_id]
orders (1) ─────────  (1) dispatch_jobs   [order_id PK/FK — transactional outbox]
orders (1) ─────────< (N) dispatch_offers [order_id FK — time-bounded rider offers]
users (1) ──────────< (N) dispatch_offers [rider_id FK]
users (1) ──────────< (N) audit_logs      [user_id — immutable REQUIRES_NEW log]
users (1) ──────────< (N) fraud_alerts    [user_id — security telemetry]
payment_events                            [standalone event_id PK — webhook replay DB]
```

### B. Table Schema & Concurrency Indexes

| Table             | Purpose                                                            | Primary / Unique Keys                            | Concurrency & Performance Indexes                                                                     |
| :---------------- | :----------------------------------------------------------------- | :----------------------------------------------- | :---------------------------------------------------------------------------------------------------- |
| `users`           | Customers, restaurants, riders, admins                             | `PK(id)`, `UNIQUE(email)`                        | `@Version` optimistic lock, `capacity`, `active_orders`                                               |
| `orders`          | Order lifecycle, total, drop coords, payment status                | `PK(id)`, `UNIQUE(customer_id, idempotency_key)` | `@Version`, `INDEX(rider_id, status)`, `INDEX(status, created_at)`                                    |
| `dispatch_jobs`   | Transactional outbox for `READY` orders awaiting dispatch          | `PK(order_id)`                                   | `INDEX(failed, next_run_at)`, `attempts`, `failed` (DLQ flag), `last_error` (`VARCHAR(300)` safe cap) |
| `dispatch_offers` | Time-bounded rider offers (`30s` default)                          | `PK(id)` (auto-generated)                        | `@Enumerated(STRING) status`, `INDEX(order_id)`, `INDEX(rider_id, status)`                            |
| `payment_events`  | Processed payment webhook IDs (replay protection)                  | `PK(event_id)`                                   | O(1) duplicate detection on webhook retries                                                           |
| `fraud_alerts`    | Security telemetry (bad signatures, replays, GPS spoofs, velocity) | `PK(id)`                                         | `type`, `user_id`, `created_at`                                                                       |
| `audit_logs`      | Immutable audit trail for auth & critical actions                  | `PK(id)`                                         | `INDEX(user_id, created_at)`, persisted in `REQUIRES_NEW` tx                                          |

---

## 3. Architectural Trade-Offs & Scaling Roadmap

| Current Decision               | Why We Chose It                                                    | Trade-Off                                | Next Step at 10x–100x Scale                                          |
| :----------------------------- | :----------------------------------------------------------------- | :--------------------------------------- | :------------------------------------------------------------------- |
| **DB-backed `dispatch_jobs`**  | Zero extra broker needed; atomic with `orders` in one transaction  | Polling adds light periodic DB read load | Migrate to Kafka, RabbitMQ, or Redis Streams                         |
| **In-memory Rate Limit & SSE** | Ultra-low latency & zero dependencies on a single instance         | State is local to one JVM instance       | Use Redis sliding-window rate limits + Redis Pub/Sub for SSE fan-out |
| **Pluggable `LocationStore`**  | Runs locally without Redis (`memory`) and scales in prod (`redis`) | Single Redis key handles all riders      | Shard GEO keys by city/zone (`riders:geo:{zone}`)                    |
| **Stateless JWT (12h)**        | Fast verification with zero DB lookup per request                  | Tokens remain valid until expiry         | Add short-lived access tokens + refresh rotation & Redis blocklist   |
| **SSE over WebSockets**        | Unidirectional live tracking works cleanly over HTTP + auto-retry  | No native bidirectional binary framing   | Add FCM / APNs for background mobile push notifications              |
| **Pessimistic Lock on Accept** | Guarantees 100% zero double-assignment under race conditions       | Brief row lock contention on hot orders  | Partition by city/zone + short transaction scope (lock < 5ms)        |
| **Rule Fallback for AI Support**| Works reliably even if external LLM key is missing or rate-limited | Rule answers are less conversational     | Add streaming LLM gateway with circuit breaker & semantic caching    |

---

## 4. Core Engineering Flows

### A. Order State Machine (Strict FSM)
Every status update is validated server-side via `OrderStatus.canMoveTo(next)` — invalid jumps (e.g., `PLACED` → `DELIVERED`) are rejected immediately with `409 INVALID_STATE`:

```text
PLACED ──► ACCEPTED ──► READY ──► PICKED_UP ──► DELIVERED
   │           │          │
   └───────────┴──────────┴──► CANCELLED
```

### B. Atomic Double-Assignment Prevention
```sql
-- Inside @Transactional with PESSIMISTIC_WRITE lock on order row
UPDATE users
SET active_orders = active_orders + 1
WHERE id = :riderId AND active_orders < capacity;
```
- If affected rows = `0`, throws `409 AT_CAPACITY` and rolls back the entire transaction.
- Checks `offer.status == PENDING`, `offer.expiresAt > Instant.now()`, and `order.riderId == null`.

### C. Idempotent Order Creation
- Clients must send `Idempotency-Key` header on `POST /api/orders`.
- Server computes a **SHA-256 hash** of the normalized payload and stores `(customer_id, idempotency_key, payload_hash)`.
- **Same key + same payload:** returns `200 OK` with existing order.
- **Same key + different payload:** logs `IDEMPOTENCY_MISUSE` fraud alert and returns `409 IDEMPOTENCY_CONFLICT`.

### D. Durable Dispatch Worker & Failure Recovery
- Moving an order to `READY` inserts a `dispatch_jobs` row in the **same DB transaction** (outbox pattern).
- `DispatchWorker` polls every `500ms`, finds the nearest online rider via `LocationStore` (`GEOSEARCH` within radius), and emits a time-bounded offer (`30s`).
- **Backoff & DLQ:** On failure, `attempts++`, safely truncates `last_error` to `300` chars (prevents PostgreSQL `value too long` errors), retries with exponential backoff (`2^n` s: `2s → 4s → 8s → 16s`), and after **5 attempts** moves to Dead-Letter Queue (`failed = true`, exposed at `GET /api/admin/dlq`).

---

## 5. Security Defense-in-Depth

| Threat                         | Mitigation Implemented                                                                                                                               |
| :----------------------------- | :--------------------------------------------------------------------------------------------------------------------------------------------------- |
| **Unauthorized Access & IDOR** | Stateless HS256 JWT (12h expiry) + `@PreAuthorize` RBAC + strict ownership checks (`OrderServiceImpl.visible()` & `CurrentUser.id(jwt) == pathId`)   |
| **Brute-Force Login**          | `LoginAttemptGuard` locks account/IP after 5 failed logins for 5 minutes (`429 LOCKED`)                                                              |
| **Forged / Replayed Webhooks** | Raw-body HMAC-SHA256 verification using constant-time `MessageDigest.isEqual`, ±300s timestamp window, `payment_events` replay deduplication, and exact order total check |
| **GPS Spoofing & Fake Delivery** | Rejects rider location jumps exceeding `200 km/h` (`422 GPS_REJECTED` + `GPS_SPOOF` alert); optional `GEOFENCE_METERS` verification on `DELIVERED`   |
| **Price Tampering**            | Client sends only `item_code` and `quantity`; prices are calculated strictly server-side from `MenuItem` enum                                        |
| **Hallucinated AI Support**    | Order IDs are verified against the authenticated user before calling the LLM; model can only read from `get_order_facts`, with rule fallback if unconfigured |
| **Secrets & Data Leakage**     | Zero hardcoded credentials in VCS (`.env.example` + git-ignored `secrets.properties`); `GlobalExceptionHandler` masks internal stack traces          |

---

## 6. Layered Package Structure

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

---

## 7. Production Readiness Checklist

- [x] **Java 25 Virtual Threads** enabled for high-throughput, non-blocking I/O handling.
- [x] **Graceful Shutdown** configured (`30s` drain window) for active HTTP/SSE requests and background jobs.
- [x] **UTC Consistency** across JVM (`Instant.now()`) and PostgreSQL timestamps to eliminate timezone drift.
- [x] **Response Compression** enabled for `application/json` and `text/event-stream` payloads.
- [x] **HikariCP Pool Tuning** (`maximum-pool-size=15`, `minimum-idle=5`, `READ_COMMITTED` isolation).
- [x] **Health & OpenAPI Probes** exposed at `/health`, `/docs`, and `/v3/api-docs`.
