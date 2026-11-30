# registry-gateway

[![CI](https://github.com/vladikata2535/registry-gateway/actions/workflows/ci.yml/badge.svg)](https://github.com/vladikata2535/registry-gateway/actions/workflows/ci.yml)
![Java 21](https://img.shields.io/badge/Java-21-blue)

A Spring Boot service that verifies a person's identity against a government-style SOAP registry and
exposes the result as a small JSON API. Registries like this are slow, occasionally fail and speak a
contract nobody wants to leak into their own systems. The gateway hides all of that behind one
versioned endpoint: it validates input before anything leaves the building, bounds every registry call
with a timeout, retries only what is worth retrying, stops calling a registry that is clearly down,
caches positive answers and keeps an audit trail of every check. The registry itself is simulated by
the `mock-registry` module; no real government system is contacted, and all people in it are fictional.

## Architecture

```mermaid
flowchart LR
    client[API client] -->|"REST/JSON + X-Api-Key"| gateway["gateway :8080"]
    gateway -->|"SOAP 1.1 over HTTP"| registry["mock-registry :8081"]
    gateway -->|"JPA, Flyway"| postgres[("PostgreSQL 16")]
```

| Module | What it is |
|---|---|
| `gateway` | The REST service. Spring Web, JAX-WS client generated from the registry WSDL, Resilience4j, Caffeine, JPA, Spring Security, Actuator. |
| `mock-registry` | Contract-first Spring Web Services endpoint (XSD to WSDL) with ten seeded people and configurable latency, faults and a number that always hangs. |

Inside the gateway the code is split by responsibility:

| Package | Responsibility |
|---|---|
| `api` | Controller, request and response records, RFC 7807 error handling |
| `identity` | The check itself: EGN validation, masking, hashing, caching, outcome rules |
| `registry` | `RegistryClient` port, SOAP adapter, resilience decorator, health indicator |
| `audit` | `identity_check` entity, repository, history queries |
| `config` | Security, request IDs, cache, executor, OpenAPI |

## Quick start

Requirements: Docker with Compose.

```bash
docker compose up --build
```

This starts PostgreSQL, the mock registry and the gateway. The gateway waits for the database and the
registry to be healthy. Swagger UI is then at http://localhost:8080/swagger-ui.html (use the
**Authorize** button with the key `local-dev-key`).

A valid document:

```bash
curl -s -X POST http://localhost:8080/api/v1/identity-checks \
  -H "X-Api-Key: local-dev-key" -H "Content-Type: application/json" \
  -d '{"personalNumber":"8503141047","documentNumber":"645128730"}'
```

```json
{
  "checkId": "0b6f7c1e-5d0a-4d8e-9a43-2f1d7e8c9b10",
  "status": "MATCH",
  "person": {
    "personalNumber": "******1047",
    "firstName": "Ivan",
    "middleName": "Petrov",
    "lastName": "Testov",
    "birthDate": "1985-03-14"
  },
  "document": { "type": "ID_CARD", "status": "VALID", "validUntil": "2031-03-14" },
  "source": "REGISTRY",
  "checkedAt": "2026-11-30T21:15:04.512Z"
}
```

Send the same request again and `source` becomes `CACHE`.

An expired document returns `DOCUMENT_INVALID`:

```bash
curl -s -X POST http://localhost:8080/api/v1/identity-checks \
  -H "X-Api-Key: local-dev-key" -H "Content-Type: application/json" \
  -d '{"personalNumber":"9509176335","documentNumber":"612874539"}'
```

A valid personal number the registry does not know returns `NOT_FOUND` with `person` and `document`
set to `null`:

```bash
curl -s -X POST http://localhost:8080/api/v1/identity-checks \
  -H "X-Api-Key: local-dev-key" -H "Content-Type: application/json" \
  -d '{"personalNumber":"8208193865","documentNumber":"600000001"}'
```

The demo timeout number makes the registry hang. After three attempts of two seconds each the gateway
answers `504` with `errorCode` `REGISTRY_TIMEOUT` in about seven seconds. Call it a few times in a row
and the circuit breaker opens: further requests fail immediately with `503` and `REGISTRY_CIRCUIT_OPEN`
until the circuit half-opens after 30 seconds.

```bash
curl -s -X POST http://localhost:8080/api/v1/identity-checks \
  -H "X-Api-Key: local-dev-key" -H "Content-Type: application/json" \
  -d '{"personalNumber":"7001011208","documentNumber":"645128730"}'
```

### Seeded people

All names are invented; the personal numbers have valid EGN checksums.

| Personal number | Document | Name | Document status | Gateway status |
|---|---|---|---|---|
| 8503141047 | 645128730 | Ivan Petrov Testov | VALID | MATCH |
| 9007022116 | 648301925 | Maria Georgieva Primerova | VALID | MATCH |
| 7811233428 | 382947156 | Georgi Stoyanov Mockov | VALID | MATCH |
| 0145094577 | 651093847 | Elena Dimitrova Fiktivna | VALID | MATCH |
| 6901305287 | 379218465 | Nikolay Hristov Obraztsov | VALID | MATCH |
| 9906301757 | 657392018 | Viktoria Nikolova Primerova | VALID | MATCH |
| 9509176335 | 612874539 | Desislava Petrova Probna | EXPIRED | DOCUMENT_INVALID |
| 6012057467 | 341928576 | Stefan Kolev Izmislenov | EXPIRED | DOCUMENT_INVALID |
| 8804288516 | 639475821 | Radostina Ilieva Demova | LOST | DOCUMENT_INVALID |
| 0342119621 | 395817264 | Kaloyan Atanasov Testov | LOST | DOCUMENT_INVALID |
| 8208193865 | any | unknown to the registry | NOT_FOUND | NOT_FOUND |
| 7001011208 | any | always times out | none | 504 |

The compose setup also injects random latency of 50 to 800 ms and a 10% SOAP fault rate. Retries absorb
almost all of those faults; the registry metrics show them.

## API

| Method | Path | Purpose |
|---|---|---|
| `POST` | `/api/v1/identity-checks` | Verify a personal number and document number against the registry |
| `GET` | `/api/v1/identity-checks/{checkId}` | Read a stored check from the audit log |
| `GET` | `/api/v1/identity-checks?from=&to=&status=&page=&size=` | Paginated history, newest first; `from`/`to` are ISO-8601 instants, `status` is `MATCH`, `DOCUMENT_INVALID`, `NOT_FOUND` or `FAILED`, `size` is at most 100 |
| `GET` | `/actuator/health`, `/actuator/health/liveness`, `/actuator/health/readiness` | Health; details only with an API key |
| `GET` | `/actuator/info` | Build information |
| `GET` | `/actuator/prometheus` | Metrics, API key required |
| `GET` | `/swagger-ui.html`, `/v3/api-docs` | API documentation |

Every response carries an `X-Request-Id` header. Errors are `application/problem+json` with a stable
`errorCode`:

| Status | errorCode | When |
|---|---|---|
| 400 | `VALIDATION_FAILED` | Invalid EGN or document number, out-of-range paging; `violations` lists the fields |
| 400 | `MALFORMED_REQUEST` | Unreadable JSON, invalid UUID or enum value |
| 401 | `UNAUTHORIZED` | Missing or unknown `X-Api-Key` |
| 404 | `CHECK_NOT_FOUND` | No stored check with that id |
| 502 | `REGISTRY_REQUEST_REJECTED` | The registry answered with a SOAP client fault |
| 503 | `REGISTRY_UNAVAILABLE` | Server faults, HTTP errors or connection failures after all retries |
| 503 | `REGISTRY_CIRCUIT_OPEN` | The circuit breaker is open; the registry is not called |
| 504 | `REGISTRY_TIMEOUT` | Every attempt exceeded the time limit |

## Design decisions

**Port and adapter.** `IdentityCheckService` depends on two interfaces: `RegistryClient` for the
registry and `IdentityCheckLog` for the audit trail. The SOAP details (generated JAX-WS classes,
`SOAPFaultException`, `XMLGregorianCalendar`) stay in the `registry` package and are translated into a
small `RegistryRecord` and a `RegistryException` carrying a `RegistryFailure`. The service logic is unit
tested with a mocked client, and replacing the transport would not touch it.

**Resilience as a decorator.** `ResilientRegistryClient` wraps the SOAP client with a time limiter, a
circuit breaker and a retry, in that order from the inside out. Each attempt runs on a virtual thread
and is cut off after 2 seconds; the caller's MDC is copied onto that thread so the request ID survives
the hop.

**Retry only transient failures.** Timeouts, HTTP errors, connection failures and SOAP *server* faults
are retried, up to three attempts with exponential backoff. A SOAP *client* fault means the registry
rejected the request itself; sending the same request again cannot succeed and only adds load to a
system that is already slow, so it is returned immediately as `502`. An open circuit is never retried
either. The same predicate decides what the circuit breaker counts as a failure, so rejected requests
do not trip it.

**Circuit breaker.** When at least half of the last 20 calls failed, the breaker opens for 30 seconds and
the gateway answers `503` without touching the registry. That protects both sides: clients get a fast
answer instead of waiting seven seconds, and a struggling registry gets room to recover. The breaker
state is part of the registry health indicator and is exported as a metric.

**Hashed cache keys.** Only `MATCH` results are cached (Caffeine, 10 minutes, bounded size).
`NOT_FOUND` and invalid documents always go to the registry, because those are the answers most likely
to change. Cache keys are HMAC-SHA256 of the personal and document number with a secret key, not the raw
values and not a plain hash: the EGN space is small enough that an unkeyed hash could be reversed by
brute force. The audit log stores the document number the same way. Validity is re-evaluated on every
cache hit, so a cached document that expires in the meantime is reported as invalid.

**Masking.** The personal number is never returned or stored in full. `PersonalNumber` and
`IdentityQuery` override `toString()` so an accidental log statement prints `******1047`. Registry SOAP
faults are not attached as causes because their text can echo request data, and validation errors are
handled before Spring would log the rejected value. Logs carry request IDs and error codes only.

**Audit does not block the check.** Every check that reaches the service, successful or failed, is
written to `identity_check` with its latency, outcome and client IP. The write is synchronous so the
returned `checkId` can be read back immediately, but a failing insert is caught, logged and counted in
the `audit.write.failures` metric; the caller still gets their answer. The audit table is the read model
for the lookup and history endpoints.

**Contract-first mock.** The mock registry is built from an XSD; Spring WS publishes the WSDL, validates
requests against the schema (which is where client faults come from) and adds the chaos. The gateway
keeps its own copy of that WSDL and generates its client from it at build time, which is how a consumer
of a third-party SOAP service usually works.

## Testing

```bash
./mvnw verify
```

- **Unit tests**: EGN validation (all three centuries, checksum remainder of 10, impossible dates, leap
  days, non-ASCII digits), masking, HMAC hashing, SOAP response mapping, identity service rules including
  caching and audit outcomes, the resilience decorator with real Resilience4j components, the request ID
  filter, the health indicator, audit failure handling, and MVC slice tests for validation, error mapping
  and security.
- **Integration tests** (`*IT`, run by Failsafe): `@SpringBootTest` with PostgreSQL in Testcontainers and
  WireMock playing the SOAP registry. They cover the happy path, `NOT_FOUND`, expired documents, cache hits,
  the audit row contents, lookup and history, request ID propagation to the registry, SOAP server and client
  faults, HTTP errors, timeout to `504`, repeated failures opening the circuit to `503`, and API key checks.
  They need Docker and are skipped without it.
- **CI** runs `mvn -B verify` on every push and pull request, then starts the full stack with
  `docker compose` and runs the curl examples above against it.

The mock registry has its own tests for the seed data, the SOAP endpoint (via `MockWebServiceClient`)
and the chaos settings.

## Configuration

Gateway:

| Variable | Default | Meaning |
|---|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/registry_gateway` | JDBC URL |
| `DB_USERNAME` / `DB_PASSWORD` | `gateway` / `gateway` | Database credentials |
| `REGISTRY_ENDPOINT` | `http://localhost:8081/ws` | SOAP endpoint of the registry |
| `REGISTRY_CONNECT_TIMEOUT` | `1s` | TCP connect timeout |
| `REGISTRY_READ_TIMEOUT` | `5s` | Socket read timeout, a backstop behind the time limiter |
| `REGISTRY_TIMEOUT` | `2s` | Time limit per registry attempt |
| `REGISTRY_RETRY_MAX_ATTEMPTS` | `3` | Attempts including the first one |
| `REGISTRY_RETRY_WAIT` | `200ms` | First backoff, doubled on each retry |
| `REGISTRY_CIRCUIT_WINDOW_SIZE` | `20` | Calls in the sliding window |
| `REGISTRY_CIRCUIT_MINIMUM_CALLS` | `10` | Calls before the failure rate is evaluated |
| `REGISTRY_CIRCUIT_FAILURE_RATE` | `50` | Failure percentage that opens the circuit |
| `REGISTRY_CIRCUIT_OPEN_DURATION` | `30s` | Time the circuit stays open |
| `IDENTITY_CACHE_TTL` | `10m` | Lifetime of a cached `MATCH` |
| `IDENTITY_CACHE_MAX_SIZE` | `10000` | Maximum cached entries |
| `GATEWAY_API_KEYS` | `local-dev-key` | Comma-separated list of accepted API keys |
| `GATEWAY_HASH_SECRET` | development value | HMAC key for cache keys and document hashes, at least 16 characters |
| `SPRING_PROFILES_ACTIVE` | none | `docker` switches console logs to structured JSON (ECS) |

Mock registry:

| Variable | Default | Meaning |
|---|---|---|
| `CHAOS_MIN_LATENCY` / `CHAOS_MAX_LATENCY` | `50ms` / `800ms` | Random latency range per request |
| `CHAOS_FAULT_RATE` | `0.1` | Share of requests answered with a SOAP server fault |
| `CHAOS_TIMEOUT_PERSONAL_NUMBER` | `7001011208` | Personal number that always hangs |
| `CHAOS_TIMEOUT_DELAY` | `30s` | How long it hangs |

### Running without Docker

Start PostgreSQL 16 with a `registry_gateway` database owned by `gateway`/`gateway`, then:

```bash
./mvnw -pl mock-registry spring-boot:run
./mvnw -pl gateway spring-boot:run
```

## Possible improvements

- Mutual TLS and WS-Security signing towards the registry, as real government exchanges require.
- Rate limiting per API key, so one client cannot exhaust the registry quota for everyone.
- Asynchronous batch checks: accept a list, return a job id, deliver results by polling or webhook.
- OAuth2 client credentials instead of static API keys, with scopes per endpoint.
- Partitioning or a retention policy for the audit table.
