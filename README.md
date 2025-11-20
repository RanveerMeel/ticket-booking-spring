# Ticket Booking Service (Spring Boot) - Distributed Locking + Monitoring

This project includes:
- Spring Boot (Gradle) ticket booking service using PostgreSQL.
- Distributed locking via Redisson (Redis) with auto-renewal (watchdog).
- Prometheus / Grafana monitoring. Exposes metrics at `/actuator/prometheus`.
- nginx reverse-proxy that load balances across 3 app containers (app1, app2, app3).
- Docker Compose to run everything locally.
- `db_init.sql` to create and seed tickets.

## Run locally (Docker Compose)
```bash
docker-compose up --build
```
- Access service through nginx on http://localhost:8080
- Prometheus: http://localhost:9090
- Grafana: http://localhost:3000 (anonymous viewer/editor enabled)
- DB: postgres:5432
- Redis: 6379

## Endpoints
- GET /tickets
- POST /purchase  { "ticketId": <id>, "buyer": "name" }
- GET /actuator/prometheus

## Notes
- Redisson uses a watchdog that will automatically extend lock lease while the process is alive; we still use tryLock with a lease in case of long waits.
- Metrics are instrumented via Micrometer (success/fail counters, lock acquire timer).
