# 🔗 Distributed URL Shortener

A production-style **Spring Boot** URL shortener built to demonstrate common system-design patterns in a single codebase.

## What it covers
- **Rate limiting** — Redis token bucket (Lua script), keyed by user ID or IP
- **Consistent hashing** — Virtual-node ring for shard-aware distributed ID generation
- **Caching** — Redis hot-URL cache on the redirect path (configurable TTL)
- **Event-driven analytics** — Redirects publish Kafka click events; consumer upserts MongoDB + increments Redis counters
- **Sharding story** — `shardKey = hash(shortCode) mod 256` models a real MongoDB hashed shard key

## Stack
`Java 17` · `Spring Boot 3.2` · `MongoDB` · `Redis` · `Kafka`

## Quick start
```bash
docker compose up -d   # MongoDB · Redis · Kafka
mvn spring-boot:run
```

## API
| Method | Path | Description |
|--------|------|-------------|
| `POST` | `/api/v1/urls` | Create short link |
| `GET` | `/api/v1/urls/{code}/redirect` | Redirect + emit click event |
| `GET` | `/api/v1/urls/{code}/analytics` | Click count (Redis → Mongo fallback) |

Built as a portfolio/interview project. MIT License.