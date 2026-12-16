---
name: spring-boot-testing
description: Testing strategies, test slice optimization, module/event testing, fault injection, contract tests, and production observability for Spring Boot 3.x+ and Java 17/21+. Use this skill when designing test suites following the testing pyramid, writing regression characterization tests before refactoring, writing fast pure-Java unit tests for domain POJOs/records, testing web controllers with @WebMvcTest and MockMvc, verifying persistence with @DataJpaTest, testing Spring Modulith modules and async events (@ApplicationModuleTest + Scenario), simulating network faults with Toxiproxy, testing emails with Mailpit, verifying API/event contracts with Pact, configuring Testcontainers, or configuring Spring Boot Actuator health probes.
allowed-tools: Read,Glob,Grep,Write,Edit,Bash
---

# Spring Boot Testing & Observability

An engineering guide and operational blueprint for building fast, reliable, and maintainable automated test suites and production observability in **Spring Boot 3.x+** and **Java 17/21+**.

Synthesizes the Testing Pyramid, slice-based isolation, **Spring Modulith** `@ApplicationModuleTest` + `Scenario`, **Testcontainers** + **Toxiproxy** + **Mailpit**, **Pact** contract testing, regression safety nets before refactoring, and **Spring Boot Actuator** observability.

---

## Core Non-Negotiable Standards

1. **Strict Testing Pyramid & Regression Safety Net**:
   - **Never refactor brownfield code without regression tests**: if integration/regression tests do not exist yet, write characterization tests verifying current external behavior *before* changing internal structure.
   - **Unit Tests (POJOs / Records / Domain)**: ~1ms execution time. Test business invariants, Value Object validation, Sealed hierarchies, and state transitions in pure Java without booting Spring.
   - **Slice Tests (`@WebMvcTest`, `@DataJpaTest`)**: Fast, narrowly scoped component tests booting only the targeted slice.
   - **Module & Architecture Tests (`@ApplicationModuleTest`, `ArchUnit`)**: Verify Bounded Context module isolation, Domain/Integration event flows (`Scenario`), and dependency boundaries.
   - **Integration / E2E Tests (`@SpringBootTest`, Testcontainers)**: Reserved for full end-to-end flows, real DBs, fault injection, and contract verification.
   - See [references/01-testing-and-observability.md](references/01-testing-and-observability.md).

2. **Web Slice Testing (`@WebMvcTest`)**:
   - Test HTTP controllers / OpenAPI delegates with `@WebMvcTest(MyController.class)`.
   - Mock collaborators using `@MockitoBean` (Spring Boot 3.4+) or `@MockBean`.
   - Verify HTTP status codes, headers (`Location`, `X-Total-Count`), and RFC 7807 `ProblemDetail` responses (`application/problem+json`) using `MockMvc` and `jsonPath()`.

3. **Persistence Slice Testing (`@DataJpaTest`)**:
   - Test Spring Data JPA repositories, custom `@Query` methods, embedded `@Embeddable` VOs, `AttributeConverter`s, and two-phase pagination with `@DataJpaTest`.
   - Use `@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)` when pairing with real databases via Testcontainers.

4. **Module Events, Network Faults (Toxiproxy), Mailpit & Pact Contracts**:
   - Verify Spring Modulith modules and `@ApplicationModuleListener` async flows with `@ApplicationModuleTest` and the `Scenario` API.
   - Test external partner timeouts, resets, and degraded connectivity deterministically using **Toxiproxy** (`ToxiproxyContainer` in Testcontainers) rather than relying on flaky mocks alone.
   - Test transactional email delivery locally/in CI using **Mailpit** (`localhost:8025` / Mailpit HTTP API) instead of mocking away template rendering + SMTP formatting.
   - Protect North-South APIs and Integration Events from breaking changes with consumer-driven contract tests (**Pact**).

5. **Production Observability & Actuator**:
   - Include `spring-boot-starter-actuator` in all production services.
   - Expose health, readiness, and liveness probes for Kubernetes: `/actuator/health/liveness`, `/actuator/health/readiness`.
   - Write custom `HealthIndicator` beans for critical external dependencies (payment gateways, message brokers).

---

## Step-by-Step Workflow

### Step 1: Pure Domain Unit Testing (VOs, Entities, Invariants)
1. Instantiate domain entities and `record` Value Objects directly in JUnit 5:
   ```java
   @Test
   void shouldPreventHiringWithNegativePrice() {
       Pacote pacote = new Pacote("Pacote Verão");
       assertThatThrownBy(() -> pacote.contratar(-100.0))
           .isInstanceOf(IllegalArgumentException.class);
   }
   ```
2. Assert invariants and explicit domain exception **types** (avoid brittle message assertions) in milliseconds without Spring annotations.

### Step 2: Controller & Persistence Slice Testing
1. Use `@WebMvcTest` + `MockMvc` + `@MockitoBean` / `@MockBean` to verify status codes, headers, Jakarta Validation, and RFC 7807 `ProblemDetail` payloads.
2. Use `@DataJpaTest` + `TestEntityManager` to verify custom `@Query` methods, `findIds` pagination, and `@Embeddable` / `AttributeConverter` mappings.

### Step 3: Modulith `Scenario`, Toxiproxy, Mailpit & Contracts
1. Use `@ApplicationModuleTest` + `Scenario` to assert that triggering a command publishes the expected Domain/Integration Event and updates downstream state.
2. Wrap partner/DB connections through **Toxiproxy** in resilience tests to verify timeouts, retries, and typed fallback exceptions (e.g., `PlataformaParceiroOfflineException`).
3. Assert rendered HTML/Handlebars emails against **Mailpit** API in notification integration tests.
4. Consult [references/01-testing-and-observability.md](references/01-testing-and-observability.md).

---

## Quick Reference Commands

| Task | Command |
| :--- | :--- |
| **Run all tests** | `./mvnw clean test` |
| **Run slice test only** | `./mvnw test -Dtest=AluguelControllerTest` |
| **Run repository tests only** | `./mvnw test -Dtest=*RepositoryTest` |
| **Inspect Actuator Health** | `curl -i http://localhost:8080/actuator/health` |
