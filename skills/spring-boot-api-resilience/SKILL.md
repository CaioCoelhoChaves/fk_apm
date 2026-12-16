---
name: spring-boot-api-resilience
description: REST API design, Contract-First OpenAPI Generator (Delegate pattern), MapStruct mapping, RFC 7807 Problem Details, and distributed resilience for Spring Boot 3.x+. Use this skill when building REST controllers or OpenAPI delegates, versioning APIs (Postel's Law), validating requests with Jakarta Bean Validation, returning ProblemDetail (application/problem+json) via @RestControllerAdvice mapped from typed domain exceptions (never parsing ex.getMessage()), designing record DTOs or State VOs, implementing X-Idempotency-Id, Spring Retry, Sagas/Watchdogs, AsyncAPI Integration Events, Spring Modulith Transactional Outbox (preventing Dual Writes), and Strangler Fig routing.
allowed-tools: Read,Glob,Grep,Write,Edit,Bash
---

# Spring Boot API Design & Distributed Resilience

An engineering guide and operational blueprint for designing modern, contract-governed, and resilient HTTP & Event APIs with **Spring Boot 3.x+** and **Java 17/21+**.

Synthesizes Richardson Maturity Level 2 RESTful standards, Contract-First **OpenAPI Generator** (*Delegate* pattern), **MapStruct** mapping, RFC 7807 Problem Details, idempotent distributed operations, **Spring Modulith Transactional Outbox**, **AsyncAPI**, and **Strangler Fig**.

---

## Core Non-Negotiable Standards

1. **Contract-First APIs (OpenAPI Generator), Versioning & MapStruct**:
   - Reach Richardson Maturity Level 2 (`201 Created` + `Location`, `204 No Content`, `200 OK`, `X-Total-Count` for pagination).
   - Never expose JPA entities in controller endpoints. Prefer **Contract-First** specs (`openapi.yaml`) with `openapi-generator-maven-plugin` (`delegatePattern = true`) for public North-South APIs, implementing `*ApiDelegate` beans in `infrastructure.controller`.
   - Govern contracts per **Postel's Law**: version breaking changes via URL path (`/v1/...`, `/v2/...`) with a communicated deprecation *sunset date*; never break existing consumers.
   - Use **MapStruct** (`@Mapper(componentModel = "spring")`) to map generated/record DTOs ↔ Domain/State VOs without manual boilerplate or silent `MappingConstants.NULL` enum drops.
   - Enforce Jakarta Bean Validation (`@NotBlank`, `@Size`, `@Positive`, `@NotNull`, `@Valid`) at controller entrypoints.
   - See [references/01-rest-api-design-and-validation.md](references/01-rest-api-design-and-validation.md).

2. **Standardized RFC 7807 Problem Details (Typed Exception Mapping)**:
   - Always return errors formatted as `application/problem+json` according to RFC 7807 via centralized `@RestControllerAdvice` using Spring Boot 3's `ProblemDetail`.
   - Map explicit, typed **Ubiquitous Language domain exceptions** (e.g., `PacoteIndisponivelException` → `422`, `PacoteNaoEncontradoException` → `404`, `PlataformaParceiroOfflineException` → `503`). **Never parse `ex.getMessage()`** to infer status codes or problem types.
   - See [references/01-rest-api-design-and-validation.md](references/01-rest-api-design-and-validation.md).

3. **Distributed Resilience & Idempotency**:
   - HTTP network interactions do NOT propagate ACID transactions across boundaries.
   - Require `X-Idempotency-Id` on critical state-changing POST/PUT requests, backed by a database unique constraint (`tx_id` / `idempotency_key`).
   - Use `@Retryable(retryFor = DataIntegrityViolationException.class)` to handle concurrent double-submit races safely, design commutative endpoints (idempotent `DELETE`, cancellation tombstones), and deploy **Watchdog** workers (`@Scheduled`) for orphan Saga recovery.
   - See [references/02-resilience-and-distributed-patterns.md](references/02-resilience-and-distributed-patterns.md).

4. **Integration Events (AsyncAPI) & Spring Modulith Transactional Outbox**:
   - Never perform **Dual Writes** (`repository.save()` followed by direct `kafkaTemplate.send()`). Modern brokers do not support 2PC.
   - Define Integration Events as versioned **Published Language** contracts (**AsyncAPI**) translated from internal Domain Events.
   - Use **Spring Modulith's Transactional Outbox** (`spring-modulith-starter-jpa` + `@ApplicationModuleListener` + `@Externalized`) to persist domain state and outgoing events atomically in one local DB transaction.
   - When extracting a Bounded Context into a separate service, route traffic incrementally using the **Strangler Fig** pattern behind an API Gateway/reverse proxy.

---

## Step-by-Step Workflow

### Step 1: API Contract, DTO Modeling & MapStruct
1. For public APIs, define `openapi.yaml` and configure `openapi-generator-maven-plugin` with `<delegatePattern>true</delegatePattern>`; implement the generated `*ApiDelegate` as a `@Component` in `infrastructure.controller`.
2. For Code-First endpoints, define immutable Java `record` DTOs with Jakarta Bean Validation and `@Valid @RequestBody`.
3. Create MapStruct mappers (`@Mapper(componentModel = "spring")`) mapping between external DTOs and Domain / `State` VOs—explicitly mapping every enum constant so missing cases fail at compile time.

### Step 2: Global Exception Handling (RFC 7807)
1. Copy `GlobalExceptionHandler.java` from `assets/templates/` into your `infrastructure.config` (or `controller`) package.
2. Add `@ExceptionHandler` methods for each explicit domain/application exception type, translating them to `ProblemDetail` (`404`, `422`, `502`/`503`) without inspecting `getMessage()`.
3. Verify error responses return `Content-Type: application/problem+json`.

### Step 3: Idempotency, Transactional Outbox & Watchdogs
1. Require `X-Idempotency-Id` on critical write operations and configure `@EnableRetry` + `@Retryable` against `DataIntegrityViolationException`.
2. For cross-context/Kafka event publication, add `spring-modulith-starter-jpa` (and `spring-modulith-events-kafka`) and handle Domain Events via `@ApplicationModuleListener` + `@Externalized("topic.v1")` instead of direct broker calls inside `@Transactional` business services.
3. Configure scheduled Watchdog tasks (`@Scheduled`) for Saga reconciliation.
4. Consult [references/02-resilience-and-distributed-patterns.md](references/02-resilience-and-distributed-patterns.md).

---

## Reusable Asset Templates

- `assets/templates/GlobalExceptionHandler.java`: RFC 7807 Problem Details controller advice covering bean validation, typed exception mapping, and fallback 500 handling.

---

## Quick Reference Commands

| Task | Command |
| :--- | :--- |
| **Generate OpenAPI delegates** | `./mvnw generate-sources` |
| **Run API slice tests** | `./mvnw test -Dtest=*ControllerTest` |
| **Check Actuator Health** | `curl -i http://localhost:8080/actuator/health` |
