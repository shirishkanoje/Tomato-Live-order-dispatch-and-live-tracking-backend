<div align="center">

<!-- Animated Typing Header -->
<img src="https://readme-typing-svg.demolab.com?font=Fira+Code&weight=700&size=28&duration=2800&pause=1000&color=FF5252&center=true&vCenter=true&width=720&lines=Tomato+Live+%F0%9F%8D%85;Order+Dispatch+%26+Live+Tracking+Backend;Java+25+%E2%80%A2+Spring+Boot+4.2+%E2%80%A2+Redis+GEO" alt="Tomato Live" />

<br />

<!-- Live Status & Action Badges -->
<p>
  <a href="https://tomato-live-order-dispatch-and-live-lp5z.onrender.com/health">
    <img src="https://img.shields.io/badge/LIVE_STATUS-ONLINE_%F0%9F%9F%A2-2EA043?style=for-the-badge&logo=render&logoColor=white" alt="Live Status" />
  </a>
  <a href="https://tomato-live-order-dispatch-and-live-lp5z.onrender.com/docs">
    <img src="https://img.shields.io/badge/SWAGGER_UI-OPEN_DOCS_%F0%9F%93%96-FF6C37?style=for-the-badge&logo=swagger&logoColor=white" alt="Swagger UI" />
  </a>
  <a href="https://tomato-live-order-dispatch-and-live-lp5z.onrender.com/v3/api-docs">
    <img src="https://img.shields.io/badge/OPENAPI_JSON-SCHEMA-3B82F6?style=for-the-badge&logo=openapiinitiative&logoColor=white" alt="OpenAPI JSON" />
  </a>
</p>

<br />

> ### 🚀 **CLICK HERE TO TEST LIVE DEPLOYMENT**
> **Base URL:** [`https://tomato-live-order-dispatch-and-live-lp5z.onrender.com`](https://tomato-live-order-dispatch-and-live-lp5z.onrender.com)  
> **👉 Interactive Swagger UI:** [`/docs`](https://tomato-live-order-dispatch-and-live-lp5z.onrender.com/docs) &nbsp;|&nbsp; **💓 Health Check:** [`/health`](https://tomato-live-order-dispatch-and-live-lp5z.onrender.com/health) &nbsp;|&nbsp; **📄 OpenAPI Schema:** [`/v3/api-docs`](https://tomato-live-order-dispatch-and-live-lp5z.onrender.com/v3/api-docs)

</div>

> **⏳ Note on Initial Load Time (Render Free Tier):**  
> This backend is deployed on **Render's Free Tier**. After a period of inactivity, the service spins down and may take **30–60 seconds to wake up** on the very first request (cold start). Once awake, all endpoints and real-time SSE streams respond normally — any initial delay is due to the free hosting tier, not the application code. Please hit [`/health`](https://tomato-live-order-dispatch-and-live-lp5z.onrender.com/health) first if it feels slow on the first click.

---

A production-oriented food delivery backend built with **Java 25 (Virtual Threads)**, **Spring Boot 4.2.x**, **PostgreSQL (Prisma)**, **Redis / Valkey GEO**, and **Server-Sent Events (SSE)**. Designed for high concurrency, idempotent operations, safe state transitions, and real-time order and rider tracking.

- **JSON Naming Strategy:** `SNAKE_CASE` (e.g., `restaurant_id`, `offer_id`, `eta_minutes`)

---

## Tech Stack

| Layer                  | Technology                                                                                  |
| :--------------------- | :------------------------------------------------------------------------------------------ |
| **Language & Runtime** | Java 25 (Virtual Threads enabled)                                                           |
| **Framework**          | Spring Boot 4.2.x (Web, Data JPA, Security, OAuth2 Resource Server, Validation, Scheduling) |
| **Database**           | PostgreSQL (Production via Prisma) / MySQL 8.0 (Local compatible)                           |
| **Cache & Geo Store**  | Redis / Valkey GEO (pluggable with in-memory fallback for local dev)                        |
| **Realtime**           | Server-Sent Events (SSE) with 15-second heartbeats                                          |
| **API Docs**           | Springdoc OpenAPI (`springdoc-openapi-starter-webmvc-ui` 2.8.5 at `/docs` & `/v3/api-docs`) |
| **Deployment**         | Docker on Render Free Tier (Oregon US West — cold start possible)                           |

---

## Evaluation Contract & Feature Status

### Mandatory Requirements (`M1–M7`)

| ID     | Feature                           | Status     | Implementation Details                                                                                                                               |
| :----- | :-------------------------------- | :--------- | :--------------------------------------------------------------------------------------------------------------------------------------------------- |
| **M1** | Auth & Roles (JWT)                | `[x]` Done | HS256 JWT (12h expiry), RBAC (`CUSTOMER`, `RESTAURANT`, `RIDER`, `ADMIN`), `@Valid` input validation, consistent error format via `GlobalExceptionHandler` |
| **M2** | Order State Machine & Idempotency | `[x]` Done | Strict `OrderStatus.canMoveTo()` (`PLACED` → `ACCEPTED` → `READY` → `PICKED_UP` → `DELIVERED` with cancellation rules), `Idempotency-Key` header + SHA-256 payload hash |
| **M3** | Rider Locations & Offline TTL     | `[x]` Done | Pluggable `LocationStore` (`redis` GEO on Render Valkey / `memory` local); riders silent for `60s` go offline                                        |
| **M4** | Race-Free Dispatch                | `[x]` Done | Durable `dispatch_jobs` outbox, `PESSIMISTIC_WRITE` row lock, atomic capacity update (`active_orders < capacity`), `30s` offer timeout, exponential backoff & DLQ |
| **M5** | Live Tracking & ETA               | `[x]` Done | `GET /api/orders/{id}/track` (SSE) streaming live status, rider coordinates, and updating ETA                                                        |
| **M6** | Signed Payment Webhook            | `[x]` Done | Constant-time HMAC-SHA256 (`X-Signature: t=<unix>,v1=<hex>`), ±300s replay window, `payment_events` idempotency table, exact amount verification     |
| **M7** | AI Support Assistant              | `[x]` Done | `POST /api/support/ask` grounded via `get_order_facts` tool with ownership check; classifies delay reasons for ops (rule-based fallback if no LLM key is set) |

### Good-to-Have & Hardening

| Feature                    | Status        | Implementation Details                                                          |
| :------------------------- | :------------ | :------------------------------------------------------------------------------ |
| **G1** Dispatch Race Tests | `[x]` Done    | JUnit 5 `DispatchRaceTest` verifying zero double assignment under concurrency   |
| **G2** Load Simulator      | `[x]` Done    | `simulator/Simulator.java` simulating concurrent orders and moving riders       |
| Brute-Force Protection     | `[x]` Done    | `LoginAttemptGuard` (5 failed attempts → 5-minute lock, returns `429 LOCKED`)   |
| GPS Anti-Spoof & Geofence  | `[x]` Done    | Rejects GPS jumps `> 200 km/h`; optional `GEOFENCE_METERS` check on `DELIVERED` |
| Admin Observability        | `[x]` Done    | `/api/admin/fraud`, `/api/admin/delays`, `/api/admin/audit`, `/api/admin/dlq`   |
| Multi-Instance SSE Scaling | `[ ]` Planned | Redis Pub/Sub fan-out and distributed rate limits                               |
| Token Revocation           | `[ ]` Planned | Short-lived access tokens + refresh rotation / Redis blocklist                  |

---

## Test Logins & Evaluation Hooks

Use these demo accounts against the live deployment (`POST /api/auth/login` or Swagger `/docs`):

| Role         | Email                      | Password       | Notes                                                   |
| :----------- | :------------------------- | :------------- | :------------------------------------------------------ |
| `ADMIN`      | `shirishkanoje9@gmail.com` | `Shirish@7820` | Full access to `/api/admin/*` and observability reports |
| `CUSTOMER`   | `customer@tomato.test`     | `Test@1234`    | Can place idempotent orders and track live              |
| `RESTAURANT` | `restaurant@tomato.test`   | `Test@1234`    | Location: `{ "lat": 18.5204, "lng": 73.8567 }`          |
| `RIDER`      | `rider@tomato.test`        | `Test@1234`    | Default capacity: `2` active orders                     |

### Automated Test Hooks (Enabled on Live Deployment)
- **Bulk Actors Hook:** `POST /api/eval/actors` *(enabled via `EVAL_ENABLED=true`)*
  - Request: `{"riders": n, "restaurants": n, "customers": n, "near": {"lat": 18.5204, "lng": 73.8567}, "rider_capacity": 2}`
  - Response: `{"riders": [{"id", "token", "capacity"}], "restaurants": [{"id", "token"}], "customers": [{"id", "token"}]}`
- **Pending Offers:** `GET /api/riders/{id}/offers` → `{"offers": [{"offer_id", "order_id"}]}`
- **Payment Webhook:** `POST /api/payments/webhook` with `WEBHOOK_SECRET=whsec_aiopen_r2_test`
  - Header: `X-Signature: t=<unix_seconds>,v1=<hex HMAC-SHA256(secret, "<t>.<raw body>")>`
  - Body: `{"id": "...", "type": "payment.succeeded", "data": {"order_id": ..., "amount": ...}}`

---

## API Overview

| Step             | Method & Endpoint                                   | Auth             | Description                                         |
| :--------------- | :-------------------------------------------------- | :--------------- | :-------------------------------------------------- |
| Health           | `GET /health`                                       | Public           | Readiness probe                                     |
| Swagger UI       | `GET /docs`                                         | Public           | Interactive OpenAPI docs (sorted by method & tag)   |
| OpenAPI JSON     | `GET /v3/api-docs`                                  | Public           | Raw OpenAPI 3 specification JSON                    |
| Register / Login | `POST /api/auth/register`, `/api/auth/login`        | Public           | Returns Bearer JWT (`role`, `id`, `token`)          |
| Rider Online     | `POST /api/riders/{id}/location`                    | `RIDER`          | Send `{ "lat": 18.5210, "lng": 73.8570 }` (60s TTL) |
| Place Order      | `POST /api/orders`                                  | `CUSTOMER`       | Requires `Idempotency-Key` header                   |
| Get Order        | `GET /api/orders/{id}`                              | Owner / `ADMIN`  | Returns `id`, `status`, `total`, and details        |
| Payment Webhook  | `POST /api/payments/webhook`                        | HMAC Header      | Verifies signature & marks order paid               |
| Update Status    | `POST /api/orders/{id}/status`                      | Role-checked     | `ACCEPTED` → `READY` → `PICKED_UP` → `DELIVERED`    |
| Pending Offers   | `GET /api/riders/{id}/offers`                       | `RIDER`          | Lists non-expired offers                            |
| Offer Stream     | `GET /api/riders/{id}/offers/stream`                | `RIDER`          | SSE live offers                                     |
| Accept Offer     | `POST /api/riders/{id}/offers/{offerId}/accept`     | `RIDER`          | Atomic lock + capacity check                        |
| Live Tracking    | `GET /api/orders/{id}/track`                        | Owner / `ADMIN`  | SSE live order status & ETA                         |
| Support          | `POST /api/support/ask`                             | Authenticated    | Grounded answers via `get_order_facts` tool         |
| Admin Reports    | `GET /api/admin/fraud`, `/delays`, `/audit`, `/dlq` | `ADMIN`          | Observability & DLQ monitoring                      |
| Eval Actors      | `POST /api/eval/actors`                             | Public / Flagged | Active when `EVAL_ENABLED=true`                     |

---

## Environment Configuration (`.env.example`)

Keep real credentials strictly in your hosting dashboard or git-ignored `secrets.properties`:

```properties
# Server
PORT=8080

# Database (PostgreSQL on Prisma/Render or MySQL local)
DB_URL=jdbc:postgresql://<host>:5432/postgres?sslmode=require
DB_USER=change-me-db-user
DB_PASSWORD=change-me-db-password

# Redis / Valkey (used when LOCATION_STORE=redis)
REDIS_URL=redis://localhost:6379
LOCATION_STORE=redis
SPRING_CACHE_TYPE=redis

# Security
JWT_SECRET=change-me-to-a-random-string-of-40-plus-characters
WEBHOOK_SECRET=whsec_aiopen_r2_test

# Admin Seeder
ADMIN_EMAIL=admin@tomato.local
ADMIN_PASSWORD=ChangeMe-Strong-123

# Evaluation & Dispatch
EVAL_ENABLED=true
GEOFENCE_METERS=0
DISPATCH_OFFER_SECONDS=30

# Optional AI Support (OpenAI-compatible endpoint; falls back to rules if blank)
AI_URL=
AI_KEY=
AI_MODEL=
