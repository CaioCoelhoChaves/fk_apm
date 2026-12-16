---
name: spring-boot-architecture
description: Architectural governance, Modular Monolith (Spring Modulith), Onion/Hexagonal boundaries, and Tactical DDD for Spring Boot 3.x+ and Java 17/21+. Use this skill when structuring Bounded Context modules (<module>/domain, application, infrastructure), separating Application Services, Domain Services, and Factories, modeling rich anti-anemic entities, Java record Value Objects, Typed Aggregate IDs, immutable State VOs, sealed interface hierarchies, Null Objects, Extension Objects, Chain of Responsibility, Anti-Corruption Layers (ACL) isolating external SDKs, enforcing immutable constructor injection, preventing Throwable.getMessage() parsing, and verifying rules with ArchUnit, jMolecules, and Spring Modulith. Pairs with software-design-techniques.
allowed-tools: Read,Glob,Grep,Write,Edit,Bash
---

# Spring Boot Architecture & Governance

An architectural guide and operational blueprint for designing, structuring, and governing enterprise **Spring Boot 3.x+** and **Java 17/21+** applications as **Modular Monoliths** applying **Onion/Hexagonal Architecture**, **Tactical DDD**, and automated **ArchUnit + jMolecules + Spring Modulith** verification.

Pairs directly with `software-design-techniques` (language-agnostic ESW-009 principles) to translate those patterns idiomatically into Spring Boot and Java.

---

## Core Non-Negotiable Standards

1. **Modular Monolith (Spring Modulith) & Onion/Hexagonal Boundaries**:
   - Organize Core Bounded Contexts as isolated modules (`<module>/domain`, `application`, `infrastructure`) rather than a single flat `controller/service/repository` tree (`service` kitchen-sink anti-pattern). *(For pure Generic/Supporting CRUD, a simpler layered structure is pragmatically acceptable.)*
   - Enforce the **Dependency Rule**: `infrastructure` (REST controllers, JPA/ORM adapters, external SDK clients) depends inward on `application` and `domain`. Domain never imports Spring Web, JPA repository adapters, or third-party SDK types.
   - Isolate external/legacy partners behind an **Anti-Corruption Layer (ACL)** (`domain`/`application` Port + `infrastructure` Adapter + Mappers).
   - Expose shared technical commons explicitly with `@ApplicationModule(type = Type.OPEN)` in `package-info.java`; keep internal domain entities and repositories hidden from other modules.
   - See [references/03-architecture-and-archunit.md](references/03-architecture-and-archunit.md).

2. **Rich Domain Model, Value Objects & Typed Aggregate IDs**:
   - Entities and Aggregate Roots encapsulate state and behavior—never expose indiscriminate public setters or raw mutable collections (always return `Collections.unmodifiableList(...)` or `List.copyOf(...)`).
   - Model Value Objects as immutable Java `record`s with compact constructor invariant validation (`Email`, `Periodo`, `Percentual`, `DadosVoo`).
   - Reference other Aggregates strictly by **Typed ID Value Objects** (`ClienteId`, `PacoteId`, `ContratacaoId`) rather than direct `@ManyToOne` object-graph pointers across Aggregate boundaries or raw interchangeable `UUID`/`String` primitives.
   - Expose immutable **State VOs** (`ClienteState`, `PacoteState`) as canonical read snapshots for mappers, templates, and events to prevent *DTO Hell*.
   - Use **Rich Enums** (`@Enumerated(EnumType.STRING)`), `sealed interface` + `permits` (with Jackson `@JsonTypeInfo`/`@JsonSubTypes` or `@Inheritance(strategy = InheritanceType.JOINED)`), **Null Object** (`SemDesconto`), **Context/Extension Objects** (ISP), and **Chain of Responsibility** (`List<Handler>`) instead of sprawling `if/switch` cascades.
   - See [references/02-domain-modeling-and-oop.md](references/02-domain-modeling-and-oop.md).

3. **Application Service vs. Domain Service vs. Factory Separation**:
   - **Application Service** (`application.service`): Stateless use-case orchestrator, `@Transactional` boundary, loads/persists Aggregate Roots, calls outbound Ports (`EmailService`, `GatewayPagamento`). Contains **no** business rules.
   - **Domain Service** (`domain.service`): Stateless pure domain policy/calculation spanning multiple Aggregates (may perform read lookups, never touches HTTP/email/infra).
   - **Factory** (`domain.factory` or static factory methods): Responsible solely for valid Aggregate creation and complex creation-time invariants.

4. **Explicit Domain Exceptions & Mandatory Constructor Injection**:
   - Extract `try/catch` blocks into focused helper methods; model domain-meaningful failures as explicit typed/checked domain exceptions in the Ubiquitous Language. **Never parse `Throwable.getMessage()`** to drive control flow or HTTP status mapping.
   - Field injection (`@Autowired` on private fields) is strictly prohibited. Declare dependencies as `private final` and inject via constructor.
   - Always set `spring.jpa.open-in-view=false` in `application.properties`.

5. **Automated Governance (ArchUnit + jMolecules + Spring Modulith)**:
   - Verify module boundaries (`ApplicationModules.of(Application.class).verify()`), DDD relationship constraints (`JMoleculesDddRules.all()`), Onion/layered rules, controller-to-repository ban, third-party SDK isolation inside ACL adapters, and the ban on `Throwable.getMessage()` parsing in CI.

---

## Step-by-Step Workflow

### Step 1: Project & Bounded Context Structuring
1. Organize packages per Bounded Context module:
   ```text
   src/main/java/br/com/empresa/<modulo>/
   ├── package-info.java              # Spring Modulith module metadata
   ├── domain/
   │   ├── model/                     # Aggregate Roots, Entities, record VOs, Typed IDs, State VOs, sealed hierarchies
   │   ├── factory/                   # Complex Aggregate Factories
   │   ├── service/                   # Stateless Domain Services (pure business rules)
   │   ├── repository/                # Domain Repository interfaces (Aggregate Roots only)
   │   ├── event/                     # Domain Events
   │   └── exception/                 # Explicit Ubiquitous Language domain exceptions
   ├── application/
   │   ├── service/                   # Application Services (use-case orchestration & @Transactional)
   │   └── ports/                     # Outbound Ports (EmailService, GatewayPagamento, etc.)
   └── infrastructure/
       ├── adapters/                  # Outbound Adapters & ACLs (Stripe, partner APIs, Mailer)
       ├── persistence/               # Spring Data JPA / Repository adapters & Converters
       ├── controller/                # REST endpoints / OpenAPI delegates & ProblemDetails advice
       ├── mapper/                    # MapStruct mappers
       └── config/                    # Spring @Configuration & @ConfigurationProperties
   ```
2. Verify `application.properties` sets `spring.jpa.open-in-view=false`.
3. Consult [references/01-bootstrap-and-configuration.md](references/01-bootstrap-and-configuration.md).

### Step 2: Tactical Domain & Pattern Design
1. Apply the 5-Question VO Heuristic (`software-design-techniques`) to turn ambiguous primitives into `record` VOs and Typed IDs (`PacoteId`, `ClienteId`).
2. Enforce invariants inside Aggregate Roots and Factories; expose immutable `State` VOs and `Collections.unmodifiableList(...)` views.
3. Replace conditional cascades and null checks with `sealed interface`, **Null Object**, **Extension Objects** (ISP), and **Chain of Responsibility**.
4. Consult [references/02-domain-modeling-and-oop.md](references/02-domain-modeling-and-oop.md).

### Step 3: Constructor Injection, ACL & Architectural Governance
1. Wire beans and Adapters with `private final` constructor injection (and `@ConditionalOnProperty` where swappable adapters apply):
   ```java
   @Service
   public class ContratacaoApplicationService {
       private final PacoteRepository pacoteRepository;
       private final GatewayPagamentoPort gatewayPagamento;

       public ContratacaoApplicationService(
               PacoteRepository pacoteRepository,
               GatewayPagamentoPort gatewayPagamento) {
           this.pacoteRepository = pacoteRepository;
           this.gatewayPagamento = gatewayPagamento;
       }
   }
   ```
2. Copy `DemoArchUnitTest.java` from `assets/templates/` into `src/test/java/<base-package>/ApplicationArchUnitTest.java` and replace `{{PACKAGE_NAME}}`.
3. Run ArchUnit + Spring Modulith verification:
   ```bash
   ./mvnw test -Dtest=ApplicationArchUnitTest
   ```
4. Consult [references/03-architecture-and-archunit.md](references/03-architecture-and-archunit.md).

---

## Reusable Asset Templates

- `assets/templates/DemoArchUnitTest.java`: ArchUnit test suite enforcing Onion/layered boundaries, controller-to-repository ban, constructor injection, SDK isolation, ban on `Throwable.getMessage()` parsing, and ready-to-enable Spring Modulith + jMolecules DDD checks.

---

## Quick Reference Commands

| Task | Command |
| :--- | :--- |
| **Run ArchUnit & Modulith checks** | `./mvnw test -Dtest=*ArchUnit*,*Modularity*` |
| **Run all tests** | `./mvnw clean test` |
| **Run Spring Boot app** | `./mvnw spring-boot:run` |
