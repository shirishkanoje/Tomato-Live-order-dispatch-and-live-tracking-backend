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

Every layer is engineered for **zero double-assignments, strict idempotency, defense-in-depth security, and graceful failure recovery** without unnecessary infrastructure bloat.

> **🔗 Live Deployment:** [`https://tomato-live-order-dispatch-and-live-lp5z.onrender.com`](https://tomato-live-order-dispatch-and-live-lp5z.onrender.com)  
> **👉 Swagger UI:** [`/docs`](https://tomato-live-order-dispatch-and-live-lp5z.onrender.com/docs) &nbsp;|&nbsp; **💓 Health Check:** [`/health`](https://tomato-live-order-dispatch-and-live-lp5z.onrender.com/health) &nbsp;|&nbsp; **📄 OpenAPI JSON:** [`/v3/api-docs`](https://tomato-live-order-dispatch-and-live-lp5z.onrender.com/v3/api-docs)  
> **⏳ Note:** Hosted on **Render Free Tier** — first request after inactivity may take 30–60 seconds to wake up (cold start due to free hosting tier, not application code).

---

## 1. High-Level System Architecture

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
