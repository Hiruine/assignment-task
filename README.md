# Sports Betting Settlement Trigger Service

Backend service that ingests sports event outcomes via a REST API, fans them through Kafka, matches them to stored bets, and settles those bets via RocketMQ.

## Architecture

```
REST → Kafka(event-outcomes) → matching → outbox → RocketMQ(bet-settlements) → settlement → DB
```

**Hexagonal (ports & adapters) + DDD.** The domain core is pure Java with no framework imports. Adapters translate between transport protocols and domain ports.

```
com.example.settlement
├── domain                # pure: no framework imports
│   ├── model             # Bet (aggregate), EventOutcome, SettleBetCommand, SettlementResult, BetStatus
│   ├── service           # BetMatchingService, SettlementService, EventOutcomeService
│   └── port
│       ├── in            # ReceiveEventOutcomeUseCase, ProcessEventOutcomeUseCase, SettleBetUseCase
│       └── out           # BetRepository, OutboxStore, IdempotencyStore, EventOutcomePublisher,
│                         #   SettlementCommandPublisher
└── adapter
    ├── config            # DomainConfig (wires domain services), RocketMqConfig
    ├── in
    │   ├── rest          # EventOutcomeController + DTOs, Idempotency-Key handling
    │   ├── kafka         # event-outcomes consumer + error handler config
    │   └── rocketmq      # bet-settlements consumer (real-mq profile only)
    └── out
        ├── persistence   # JPA entities, repository/outbox/idempotency impls, DataSeeder
        ├── kafka         # Kafka producer (EventOutcomeKafkaPublisher)
        ├── rocketmq      # real + mock SettlementCommandPublisher impls
        └── relay         # Camel outbox polling relay
```

### Domain purity (ArchUnit)

An [ArchUnit test](src/test/java/com/example/settlement/domain/ArchitectureTest.java) enforces that `domain..` never references `adapter..`, Spring, JPA, Kafka, Camel, or
RocketMQ packages. The build fails if the boundary is violated.

### Why two brokers?

- **Kafka** — replayable ingestion log with consumer-group semantics. Event outcomes are keyed by `eventId` for per-event ordering.
- **RocketMQ** — reliable point-to-point settlement commands with built-in retry and DLQ support.

### Event-driven choreography

This is event-driven *choreography*, not a saga — there are no compensating transactions. Each service reacts to events independently.

## Running

### Prerequisites

- Java 21
- Docker (for Kafka in tests and manual runs)

### Default profile (`mock-mq`) — no RocketMQ broker needed

```bash
# Start Kafka
docker compose up -d kafka

# Run the application
./gradlew bootRun

# Or with explicit profile
SPRING_PROFILES_ACTIVE=mock-mq ./gradlew bootRun
```

Under `mock-mq`, the RocketMQ publisher logs the serialized settlement command payload and directly invokes the settlement service. The full pipeline works end-to-end without a RocketMQ broker.

### Real RocketMQ profile (`real-mq`)

```bash
# Start Kafka + RocketMQ
docker compose --profile real-mq up -d

# Run with real-mq profile
SPRING_PROFILES_ACTIVE=real-mq ./gradlew bootRun
```

### Running tests

```bash
./gradlew test       # unit + slice tests
./gradlew verify     # all tests including E2E (requires Docker for Testcontainers)
```

### Local integration testing (real brokers)

Full runbook in [LOCAL_DEV.md](LOCAL_DEV.md). Quick path:

```bash
docker compose up -d                                  # Kafka + RocketMQ + dashboards
SPRING_PROFILES_ACTIVE=real-mq ./gradlew bootRun      # app on host against real brokers
```

Dashboards: Kafka UI `:8089`, RocketMQ dashboard `:8088`, H2 console `/h2-console`.

### API

```bash
# Post an event outcome
curl -X POST http://localhost:8080/api/v1/events/outcomes \
  -H "Content-Type: application/json" \
  -H "Idempotency-Key: my-unique-key" \
  -d '{"eventId":"match-001","eventName":"Championship Final","eventWinnerId":"team-a"}'

# Inspect a bet (read-only test affordance)
curl http://localhost:8080/api/v1/bets/bet-001

# List bets by event
curl http://localhost:8080/api/v1/bets?eventId=match-001
```

The `Idempotency-Key` header is optional. If omitted, the server generates a UUID and returns it in the response header.

### Seeded demo data

| Bet ID   | Event     | User   | Predicted Winner | Stake   | Odds |
|----------|-----------|--------|------------------|---------|------|
| bet-001  | match-001 | user-001 | team-a         | 100.00  | 2.50 |
| bet-002  | match-001 | user-002 | team-b         | 50.00   | 1.80 |
| bet-003  | match-002 | user-001 | team-c         | 200.00  | 3.00 |
| bet-004  | match-002 | user-003 | team-d         | 75.00   | 2.00 |

POST an outcome for `match-001` with `eventWinnerId: "team-a"` → bet-001 settles as WON (payout 250.00), bet-002 settles as LOST (payout 0).

## Idempotency — three checkpoints

| Layer          | Key                    | Purpose                                           |
|----------------|------------------------|----------------------------------------------------|
| REST           | `Idempotency-Key` header | Prevents duplicate Kafka publishes from retried HTTP calls |
| Kafka consumer | `eventId`              | Real guard against duplicate fan-out               |
| RocketMQ consumer / mock publisher | `commandId` | Prevents duplicate settlement; backed by aggregate invariant |

The `commandId` is generated when the outbox row is inserted and travels end-to-end through RocketMQ.

**Caveat:** An auto-generated `Idempotency-Key` (when the header is absent) only dedupes when the client resends the *same key*. A retry that omits the header gets a fresh key and is treated as a new request — the Kafka consumer dedup on `eventId` is the real protection against duplicate fan-out.

## Atomicity & failure handling

- **Matching transaction:** The bet status write (`PENDING → SETTLING`) and outbox insert share one `@Transactional` method. Both commit or both roll back.
- **Settlement transaction:** The terminal state write (`SETTLING → SETTLED_WON/LOST`) and optional wallet credit share one transaction.
- **Kafka error handling:** `DefaultErrorHandler` with `DeadLetterPublishingRecoverer` — retries 3 times, then routes to a dead-letter topic. The offset only advances after the transaction commits.
- **Camel relay:** Redelivery policy with 3 retries. Failed entries have their `attempts` counter incremented; entries with `attempts >= 5` are skipped.

## Bet lifecycle

```
PENDING → SETTLING → SETTLED_WON
                   → SETTLED_LOST
```

- `markSettling()`: Only `PENDING` bets can advance. Guarded by the aggregate.
- `settle(eventWinnerId)`: Only `SETTLING` bets are settled. On a terminal bet, `settle()` is a no-op — the idempotency backstop. The win/loss decision lives on the `Bet` aggregate, not in services.

## Implemented vs. production evolution

### Implemented

- Outbox pattern with Camel polling relay over H2 behind a driven adapter port
- REST `Idempotency-Key` with auto-generation and response caching
- Kafka consumer dedup on `eventId`
- RocketMQ consumer dedup on `commandId`
- `Bet.settle()` terminal-state invariant — the final idempotency backstop
- Hexagonal architecture with pure domain core (no framework imports)
- Kafka error handling with dead-letter topic routing
- Camel relay with redelivery policy and dead-letter handling
- Mock RocketMQ publisher for zero-broker development

### Production evolution (not built)

- **CDC-based outbox relay:** Replace the Camel polling relay with log-based CDC (Debezium outbox-event-router) over a real PostgreSQL database. This removes the poll interval and the relay process entirely, at the cost of requiring a real database — which is why it is out of scope here.
- **Distributed transactions:** XA or Saga orchestration for cross-service consistency.
- **Observability:** Distributed tracing (OpenTelemetry), metrics (Micrometer), structured logging.
- **Crash durability:** The in-memory H2 outbox guarantees **transactional atomicity** within a running process, but **not crash-durability**. On JVM crash, uncommitted outbox entries and in-flight settlements are lost. A production system would use a durable database (PostgreSQL, MySQL) to survive process restarts.
