# Distributed URL Shortener (with analytics)

Interview-oriented **Spring Boot** service that bundles common system-design talking points in one codebase:

| Topic | What this repo does |
|--------|----------------------|
| **Rate limiting** | Redis-backed **token bucket** (Lua), keyed by `X-User-Id` or client IP; applied to `/api/v1/**`. |
| **Consistent hashing** | Virtual-node ring assigns a **logical shard** per routing key; Redis `INCR` per shard feeds **distributed-style IDs**. |
| **Caching** | Redis cache for **hot long URLs** on the redirect path (TTL configurable). |
| **Event-driven analytics** | Redirects emit **Kafka** click events; a consumer **upserts MongoDB** and **increments Redis** for fast reads. |
| **Sharding story** | Each mapping stores `shardKey = hash(shortCode) mod 256` — the field you’d align with a **hashed shard key** in a real MongoDB sharded cluster. |
| **REST versioning** | All routes under **`/api/v1/...`** with **`Api-Version: 1`** response header. |

---

## Technology stack

| Layer | Technology | Version / notes |
|--------|------------|------------------|
| Language | **Java** | 17 (`java.version` in `pom.xml`) |
| Framework | **Spring Boot** | 3.2.5 (`spring-boot-starter-parent`) |
| Build | **Apache Maven** | Via Spring Boot parent |
| Web / REST | **Spring Web (MVC)** | `spring-boot-starter-web` — embedded Tomcat, `RestController`, JSON |
| Persistence | **Spring Data MongoDB** | `spring-boot-starter-data-mongodb` — documents, `MongoRepository` |
| Cache / rate limit store | **Spring Data Redis** | `spring-boot-starter-data-redis` — `StringRedisTemplate`, Lua scripts |
| Messaging | **Spring for Apache Kafka** | `spring-kafka` — `KafkaTemplate`, `@KafkaListener` |
| Validation | **Jakarta Bean Validation** | `spring-boot-starter-validation` — `@Valid`, `@NotBlank`, `@Size` |
| Observability | **Spring Boot Actuator** | `spring-boot-starter-actuator` — health/metrics (see `application.yml`) |
| Boilerplate reduction | **Lombok** | `@Data`, `@RequiredArgsConstructor`, `@Slf4j`, builders, etc. |
| Tests | **spring-boot-starter-test**, **spring-kafka-test** | Test scope |

External systems this app talks to: **MongoDB**, **Redis**, **Kafka** (see Docker section below).

---

## Maven dependencies (`pom.xml`)

- `spring-boot-starter-web`
- `spring-boot-starter-data-mongodb`
- `spring-boot-starter-data-redis`
- `spring-kafka`
- `spring-boot-starter-validation`
- `spring-boot-starter-actuator`
- `lombok` (optional)
- `spring-boot-starter-test`, `spring-kafka-test` (test)

---

## Annotations used in this project

Grouped by source: **Spring Boot / Spring Framework**, **Spring Data**, **Spring Kafka**, **Jakarta**, **Jackson**, **Lombok**.

### Spring Boot

| Annotation | Where it appears | Role |
|------------|------------------|------|
| `@SpringBootApplication` | `UrlShortenerApplication` | Marks the main class: component scan, auto-configuration, and Spring Boot entry point. |
| `@EnableKafka` | `UrlShortenerApplication` | Enables detection of `@KafkaListener` and Kafka infrastructure beans. |

### Spring context & configuration

| Annotation | Where it appears | Role |
|------------|------------------|------|
| `@Configuration` | `RedisConfig`, `WebConfig`, `HashRingConfig`, `KafkaTopicConfig` | Declares a class as a source of `@Bean` definitions or MVC/interceptor setup. |
| `@Bean` | `RedisConfig`, `HashRingConfig`, `KafkaTopicConfig` | Registers factory methods as Spring beans (`StringRedisTemplate`, `ConsistentHashRing`, `NewTopic`). |

### Spring Boot configuration properties

| Annotation | Where it appears | Role |
|------------|------------------|------|
| `@ConfigurationProperties(prefix = "app")` | `AppProperties` | Binds `application.yml` keys under `app.*` into a typed bean. |

### Spring stereotype (component model)

| Annotation | Where it appears | Role |
|------------|------------------|------|
| `@Component` | `AppProperties`, `TokenBucketRedisRateLimiter`, `RateLimitInterceptor`, `ShortCodeGenerator`, `ClickEventProducer`, `AnalyticsEventListener` | Generic Spring-managed bean. |
| `@Service` | `UrlService`, `UrlCacheService`, `AnalyticsCacheService` | Same as `@Component`; semantic marker for the service layer. |

### Spring Web (REST)

| Annotation | Where it appears | Role |
|------------|------------------|------|
| `@RestController` | `UrlV1Controller` | REST controller: `@Controller` + `@ResponseBody` on class methods. |
| `@RequestMapping` | `UrlV1Controller` | Base path for the controller (`/api/v1/urls`). |
| `@GetMapping` / `@PostMapping` | `UrlV1Controller` | HTTP method + path mapping for handler methods. |
| `@PathVariable` | `UrlV1Controller` | Binds URI template variable (`{shortCode}`) to a method parameter. |
| `@RequestBody` | `UrlV1Controller` | Deserializes JSON request body into `CreateUrlRequest`. |
| `@RequestHeader` | `UrlV1Controller` | Binds HTTP headers (`User-Agent`, etc.) to parameters. |
| `@RestControllerAdvice` | `GlobalExceptionHandler` | Global `@ControllerAdvice` for REST APIs (exception → JSON). |
| `@ExceptionHandler` | `GlobalExceptionHandler` | Maps specific exceptions to HTTP responses. |

### Spring Web MVC (interceptors)

| Annotation | Where it appears | Role |
|------------|------------------|------|
| `WebMvcConfigurer` (interface) | `WebConfig` | Callback for `addInterceptors` to register `RateLimitInterceptor`. |
| `@Override` | `WebConfig`, `RateLimitInterceptor` | Implements interface methods (`addInterceptors`, `HandlerInterceptor.preHandle`). |

### Spring Data MongoDB

| Annotation | Where it appears | Role |
|------------|------------------|------|
| `@Document` | `UrlMapping`, `UrlAnalyticsDocument` | Maps the class to a MongoDB collection name. |
| `@Id` | `UrlMapping`, `UrlAnalyticsDocument` | Marks the document identifier field. |
| `@Indexed` | `UrlMapping`, `UrlAnalyticsDocument` | Declares an index (here `unique` on `shortCode`). |

*(Repositories `UrlMappingRepository` / `UrlAnalyticsRepository` extend `MongoRepository` — no extra annotations on the interfaces beyond Spring Data’s proxy generation.)*

### Spring Kafka

| Annotation | Where it appears | Role |
|------------|------------------|------|
| `@KafkaListener` | `AnalyticsEventListener` | Subscribes to the clicks topic and invokes `onClick` for each message. |

### Jakarta EE (Servlet & Validation)

| Annotation | Where it appears | Role |
|------------|------------------|------|
| `@Valid` | `UrlV1Controller` | Triggers validation on `CreateUrlRequest` after binding. |
| `@NotBlank`, `@Size` | `CreateUrlRequest` | Bean Validation constraints on record components. |

### Jackson (JSON)

| Annotation | Where it appears | Role |
|------------|------------------|------|
| `@JsonProperty` | `ClickEvent` | JSON field names for the Kafka payload / record serialization. |

### Lombok

| Annotation | Where it appears | Role |
|------------|------------------|------|
| `@Data` | Domain entities, `AppProperties`, nested config classes | Getters, setters, `equals`, `hashCode`, `toString`. |
| `@RequiredArgsConstructor` | Most Spring beans, controllers, config | Constructor injection for `final` fields. |
| `@Slf4j` | `ClickEventProducer`, `AnalyticsEventListener` | Adds a `log` field (SLF4J). |
| `@Builder`, `@NoArgsConstructor`, `@AllArgsConstructor` | `UrlMapping`, `UrlAnalyticsDocument` | Builder pattern and constructors for Mongo / mapping. |

---

## Docker

### `docker-compose.yml` — infrastructure containers

These are the **services** (container names follow Compose defaults: project prefix + service name).

| Service name | Docker image | Purpose |
|--------------|--------------|---------|
| **mongodb** | `mongo:7` | MongoDB 7 document store; port **27017**; volume `mongo_data`; database `urlshortener`. |
| **redis** | `redis:7-alpine` | Redis 7 (Alpine); port **6379**; used for rate limiting, URL cache, analytics counters, ID sequences. |
| **zookeeper** | `confluentinc/cp-zookeeper:7.6.1` | ZooKeeper for Kafka (Confluent Platform **7.6.1**); port **2181**. |
| **kafka** | `confluentinc/cp-kafka:7.6.1` | Kafka broker; ports **9092** (host) and **29092** (internal); depends on `zookeeper`. |

Start everything:

```bash
docker compose up -d
```

### `Dockerfile` — application container (optional)

After `mvn package`, the **Dockerfile** builds a runtime image from:

- **Base image:** `eclipse-temurin:17-jre-alpine` (Eclipse Temurin OpenJDK 17 JRE on Alpine Linux)
- **Artifact:** `target/distributed-url-shortener-*.jar` copied as `app.jar`
- **Port:** 8080

This image is **not** included in `docker-compose.yml` by default; you run the app with `mvn spring-boot:run` locally or add a `app` service that builds this image and points `MONGODB_URI` / `REDIS_HOST` / `KAFKA_BOOTSTRAP_SERVERS` at the compose network.

---

## Run locally

1. Start infrastructure:

```bash
docker compose up -d
```

2. Run the app (defaults match Compose ports):

```bash
mvn spring-boot:run
```

Override as needed: `MONGODB_URI`, `REDIS_HOST`, `KAFKA_BOOTSTRAP_SERVERS`.

## API (v1)

| Method | Path | Description |
|--------|------|-------------|
| `POST` | `/api/v1/urls` | Body: `{ "longUrl": "https://example.com", "userId": "optional" }` → creates short code. |
| `GET` | `/api/v1/urls/{shortCode}/redirect` | `302` to stored URL; publishes click event to Kafka. |
| `GET` | `/api/v1/urls/{shortCode}/analytics` | Approximate **total clicks** (Redis hot path, Mongo fallback / source of truth). |

Optional header **`X-User-Id`**: used for **rate-limit identity** (and as **routing key** for ID generation when `userId` is omitted in the body).

## How to narrate in an interview

- **Scale-out**: Stateless app instances; shared Redis + Kafka + MongoDB; cache absorbs read spikes on popular links.
- **ID generation**: Consistent hash spreads sequence ownership across logical shards; avoids a single DB auto-increment bottleneck (Redis `INCR` per shard).
- **Analytics**: Async pipeline decouples redirect latency from aggregation; Kafka partitions keyed by `shortCode` keep per-link ordering if you add richer event types later.
- **MongoDB sharding**: In production you’d choose a **high-cardinality** shard key (often **hashed `shortCode`** or hash of `shortCode`) for even chunk distribution; `shardKey` on the document models that decision.
- **Hardening** (called out, not all implemented): open-redirect URL allowlists, signed short links, auth for create, idempotent create, GDPR deletes, dead-letter topics, exactly-once analytics if required.

## License

MIT (or change to match your portfolio).
