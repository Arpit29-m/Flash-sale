# Flash Sale Engine

A high-throughput backend system that handles massive traffic spikes during e-commerce flash sales — without overselling inventory or collapsing the database under concurrent write load.

The core problem is straightforward but genuinely hard to solve: when 50,000 users click "Buy Now" in the same second for 500 units of stock, how do you guarantee exactly 500 orders get confirmed and nobody else? And how do you do it fast enough that users don't just see timeouts? This project is my attempt at answering that properly.

---

## Tech Stack

| | |
|---|---|
| **Backend** | Java 17, Spring Boot 3 |
| **Cache + Locking** | Redis, Redisson |
| **Message Broker** | Apache Kafka |
| **Database** | PostgreSQL |
| **AI Integration** | Spring AI |
| **Monitoring** | Prometheus, Grafana |
| **Infrastructure** | Docker, Docker Compose |

---

## The Architecture

Three loosely coupled services, each with a single responsibility:

**Inventory Service** — owns stock management. Every buy request hits Redis first, not the database. Stock counts live in Redis as atomic counters. Distributed locks via Redisson ensure only one thread can check-and-decrement at a time.

**Order Service** — handles order placement. Once the inventory check passes and the lock is released, the order event goes to Kafka immediately and the user gets a confirmation response. The database write happens asynchronously — the API never blocks waiting for PostgreSQL.

**Analytics Service** — consumes the same Kafka events, tracks order velocity in real time, and uses Spring AI to automatically generate supplier alert payloads when stock drops below a configured threshold.

---

## How One Request Actually Flows

```
User hits Buy Now
      │
      ▼
Spring Boot API receives request
      │
      ▼
Redisson acquires distributed lock on product ID
(only one thread gets this — everyone else waits or fails fast)
      │
      ▼
Redis stock check  ──── stock = 0? ──── Reject: "Sale ended"
      │
   stock > 0
      │
      ▼
Redis DECR (atomic) — stock goes 500 → 499
      │
      ▼
Lock released
      │
      ▼
Order event published to Kafka topic
      │
      ▼
"Order confirmed" returned to user in < 50ms
      │
      ▼ (async, decoupled)
Kafka consumer writes final order to PostgreSQL
```

The database never sees the raw traffic spike. It processes writes at whatever rate it's comfortable with. Kafka holds the queue.

---

## Why This Approach

**Why Redis for stock, not PostgreSQL?**
Database row locks under 50,000 concurrent requests cause lock contention that kills throughput. Redis operates in memory and handles atomic operations in under a millisecond. The stock count in Redis is the fast validation layer — PostgreSQL is the final record of truth written asynchronously.

**Why Redisson distributed locks over Java's `synchronized`?**
`synchronized` only works within a single JVM. The moment you run two instances of the service, it does nothing. A Redis-backed distributed lock works across every instance because the lock lives in a shared external system.

**Why Kafka between the API and the database?**
Writing to PostgreSQL on every request synchronously means your API response time equals your DB write time — under load that cascades into timeouts. Kafka decouples them: the API responds instantly after validation, Kafka delivers the event to the DB writer at a steady rate. The user experience stays fast, the database stays stable.

**Why Spring AI?**
Every real flash sale system needs a supply chain response when stock runs low. Spring AI connects the analytics service to an LLM that generates structured supplier alert messages automatically — current stock, sales velocity, recommended reorder quantity — without anyone watching a dashboard.

---

## Running Locally

```bash
git clone https://github.com/Arpit29-m/flash-sale.git
cd flash-sale

# Starts Redis, Kafka, Zookeeper, PostgreSQL, and all services
docker compose up -d

# Verify everything is up
docker compose ps
```

Services will be available at:
- Inventory Service → `http://localhost:8080`
- Order Service → `http://localhost:8081`
- Analytics Service → `http://localhost:8082`
- Grafana dashboard → `http://localhost:3000`

---

## Load Testing

I used k6 to simulate flash sale traffic. To run the same test:

```bash
# Install k6 first: https://k6.io/docs/get-started/installation
k6 run load-test/flash-sale-test.js
```

The test script ramps up to 5,000 virtual users over 30 seconds, all hitting the same product with 500 units in stock. Expected result: exactly 500 confirmed orders, everyone else gets a clean rejection, zero oversell.

---

## Monitoring

Grafana is included in the Docker Compose setup. After `docker compose up`, open `http://localhost:3000` (default credentials: admin / admin).

The dashboard tracks:
- API request throughput and P99 latency
- Redis lock acquisition rate and contention
- Kafka consumer lag (how far behind the DB writer is)
- JVM heap usage across services

Running the k6 load test while watching this dashboard is the clearest way to see the system behaving correctly under pressure.

---

## Tests

```bash
./mvnw test
```

Key test: `InventoryConcurrencyTest` — simulates 1,000 concurrent threads competing for 500 units and asserts the final confirmed order count is exactly 500 with zero oversell. This is the core guarantee the whole system is built around.

---

## What's Still On My List

Kubernetes manifests for horizontal pod autoscaling — the Order Service is the obvious first candidate since it's stateless and the most likely bottleneck under real traffic. Also planning to add a circuit breaker via Resilience4j so a Redis or Kafka degradation doesn't take the whole API down with it.
