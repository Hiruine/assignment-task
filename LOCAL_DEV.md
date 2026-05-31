# Local Dev & Integration Runbook

Goal: run the service against **real Kafka and RocketMQ in Docker** (not the mock), with the app on the host, and exercise the full pipeline by hand —
`POST → Kafka → match → outbox → RocketMQ → settle → DB` — watching each hop. This is the `real-mq` path; `mock-mq` stays the default for unit/CI.

---

## Topology

App runs on the **host** (`./gradlew bootRun`); brokers run in **Docker**. Brokers must advertise **host-reachable** addresses:

- **Kafka** advertises `localhost:9092` to host clients (dual-listener setup: `PLAINTEXT` internal on `kafka:29092`, `PLAINTEXT_HOST` external on `localhost:9092`).
- **RocketMQ** nameserver hands the client a broker address; the broker registers `brokerIP1 = 127.0.0.1` so the host app can reach it via published ports.
- **RocketMQ broker** defaults to `-Xmx8g`; overridden to ~512m via `JAVA_OPT_EXT` in docker-compose.

---

## Preflight

Free ports: `9092, 9876, 10909–10912, 8088, 8089` and the app's `8080`. Give Docker Desktop ≥ 4 GB.

## Bring up infra

```bash
docker compose up -d
docker compose ps                 # all healthy/running
docker compose logs -f broker     # watch for "boot success" and registration to namesrv
```

Sanity-check broker reachability **from the host**:

```bash
docker compose exec kafka /opt/kafka/bin/kafka-broker-api-versions.sh --bootstrap-server localhost:9092
# RocketMQ: dashboard at http://localhost:8088 should list broker-a under Cluster
```

## Create topics explicitly

Auto-create is on, but create them deliberately so partitions are intentional:

```bash
docker compose exec kafka /opt/kafka/bin/kafka-topics.sh \
  --create --topic event-outcomes --partitions 3 --replication-factor 1 \
  --bootstrap-server localhost:9092

docker compose exec broker sh mqadmin updateTopic \
  -n namesrv:9876 -c DefaultCluster -t bet-settlements
```

Verify in Kafka UI (`http://localhost:8089`) and the RocketMQ dashboard (`http://localhost:8088`).

## Start the app against real brokers

```bash
SPRING_PROFILES_ACTIVE=real-mq ./gradlew bootRun
```

Confirm in logs: Kafka consumer joined group, RocketMQ producer/consumer started against `localhost:9876`, seeded bets loaded as `PENDING`.

## Tail the two topics (separate terminals)

```bash
# event-outcomes
docker compose exec kafka /opt/kafka/bin/kafka-console-consumer.sh \
  --bootstrap-server localhost:9092 --topic event-outcomes --from-beginning

# bet-settlements: use the RocketMQ dashboard → Message → topic bet-settlements
```

## Fire the happy path

```bash
curl -i -X POST http://localhost:8080/api/v1/events/outcomes \
  -H "Content-Type: application/json" \
  -H "Idempotency-Key: demo-001" \
  -d '{"eventId":"match-001","eventName":"Final","eventWinnerId":"team-a"}'
```

Walk the chain:

1. Response is `202 Accepted`; echoed `Idempotency-Key` header present.
2. `event-outcomes` consumer terminal shows the message (keyed by `match-001`).
3. App logs: consumer received → matched N bets → marked `SETTLING` → wrote N outbox rows.
4. RocketMQ dashboard: N messages on `bet-settlements`.
5. App logs: relay published + marked `SENT` → consumer settled → `WON`/`LOST`.
6. Verify terminal state:
   ```bash
   curl http://localhost:8080/api/v1/bets/bet-001   # SETTLED_WON, payout 250.00
   curl http://localhost:8080/api/v1/bets/bet-002   # SETTLED_LOST, payout 0
   ```
   H2 console at `/h2-console` shows outbox rows `SENT`.

## Idempotency drills

- **Same key replay:** repeat the POST with `Idempotency-Key: demo-001`. Expect `202` replayed, **no** new `event-outcomes` message, no double settle. (REST layer.)
- **Same event, new key:** POST with `Idempotency-Key: demo-002`, same body. A new Kafka message **is** published, but the consumer dedupes on `eventId=match-001` → **no
  ** new outbox rows, bets unchanged. (Kafka-consumer layer.)
- **Terminal no-op:** confirm an already-settled bet never flips again — the aggregate invariant is the backstop.

## Failure drill (outbox decoupling)

```bash
docker compose stop broker        # RocketMQ down
# POST a fresh outcome (new eventId, new key)
```

Matching still commits `SETTLING` + outbox rows (Kafka side unaffected), the relay's publish **fails and retries**, rows stay `PENDING`. Then:

```bash
docker compose start broker
```

On the next poll the relay drains the backlog and rows flip to `SENT`; bets settle.

## Consumer-group lag check

```bash
docker compose exec kafka /opt/kafka/bin/kafka-consumer-groups.sh \
  --bootstrap-server localhost:9092 --describe --group settlement-group
```

Lag should return to 0 after processing.

## Teardown

```bash
docker compose down            # stop and remove
docker compose down -v         # also drop volumes
```

The DB is in-memory — restarting the app reseeds clean bets.

---

## Dashboards

| Service            | URL                              |
|--------------------|----------------------------------|
| Kafka UI           | http://localhost:8089            |
| RocketMQ Dashboard | http://localhost:8088            |
| H2 Console         | http://localhost:8080/h2-console |

## Gotcha reference

- **Kafka "connection refused" from host** → advertised listeners. The dual `PLAINTEXT`/`PLAINTEXT_HOST` split is mandatory when clients live both inside and outside
  Docker.
- **RocketMQ `sendDefaultImpl ... timeout`** → `brokerIP1`. The nameserver returned the broker's internal IP; `brokerIP1=127.0.0.1` fixes it.
- **RocketMQ broker OOM** → default `-Xmx8g`. The `JAVA_OPT_EXT` heap override in docker-compose fixes it.
- **`broker.conf` not found** → mounted to `/etc/rocketmq/broker.conf` with `-c` flag to avoid versioned path issues.
