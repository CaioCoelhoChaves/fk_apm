---
name: software-design-techniques
description: Language-agnostic pragmatic software design, evolutionary architecture, Clean Code, and Domain-Driven Design (DDD) principles derived from ESW-009 (Software Design Techniques). Use this skill whenever designing new features or modules, modeling domains (Ubiquitous Language, Bounded Contexts, Entities, Value Objects, Aggregates, Invariants, Domain/Application Services, Repositories, Domain & Integration Events, CQRS), refactoring brownfield/legacy code, reviewing architecture or code smells (Primitive Obsession, Shotgun Surgery, God Object, DTO Hell), governing API/event contracts (OpenAPI, AsyncAPI, versioning, Postel's Law), designing extensible database schemas, applying design patterns (ACL, Chain of Responsibility, Null Object, Context/Extension Objects, Factory, Transactional Outbox, Strangler Fig), or deciding between Modular Monolith and Microservices in any programming language.
allowed-tools: Read,Glob,Grep,Write,Edit,Bash
---

# Software Design Techniques (Language-Agnostic)

A pragmatic, language-agnostic engineering guide synthesizing **Clean Code**, **Strategic & Tactical Domain-Driven Design (DDD)**, **Evolutionary Architecture**, and **Contract Governance** from ESW-009.

> **Guiding Philosophy — Balanced Pragmatism:** Avoid both *pure academic dogmatism* (over-engineering simple CRUD) and *blind pragmatism* (letting software rot under delivery pressure). **Do what makes the most sense for the team and the project**—most real systems are **brownfield**, not greenfield, so optimize for safe, incremental evolution.

---

## Disciplines by Abstraction Level & Quality (ISO 25010)

Map every design decision to the right abstraction level:

| Abstraction Level | Focus | Primary Discipline | ISO 25010 Quality Contribution | Artifacts |
| :--- | :--- | :--- | :--- | :--- |
| **Architecture** | High-level system structure, tech isolation, component boundaries | Clean / Onion / Hexagonal Architecture | Modularity, Interoperability | C4 Context & Containers, Context Map |
| **Design (Structural)** | Modules, domain rules, contracts, data models | Strategic & Tactical DDD | Modularity, Reusability | C4 Components, Class/Sequence/ER diagrams, OpenAPI/AsyncAPI |
| **Code** | Implementation details, functions, error flows, unit tests | Clean Code & Disciplined Refactoring | Testability, Modifiability, Analysability | Source code, Unit & Integration tests |

---

## Core Non-Negotiable Principles

1. **Refactoring Safety Net & Boy Scout Rule**
   - Refactoring alters internal structure **without changing external behavior**. Never refactor without regression or integration tests verifying current behavior first; write characterization tests before touching legacy code.
   - Apply the **Boy Scout Rule**: leave every touched module cleaner than you found it (remove a duplication, simplify a conditional, clarify a name) and track impact via objective metrics (lines of code, structural complexity, coupling factor).

2. **Ubiquitous Language & Bounded Contexts**
   - Maintain a living **Ubiquitous Language**: one unambiguous term per concept used consistently by domain experts, analysts, and code (classes, functions, parameters, schemas).
   - **Polysemy Rule:** One term = one meaning within a Bounded Context. If a term means two different things (e.g., *Order* in Sales vs. Shipping vs. Billing), you have **two Bounded Contexts**—separate them logically before splitting physically.
   - Protect your domain when integrating with external or legacy models you do not control by introducing an **Anti-Corruption Layer (ACL)** rather than adopting a *Conformist* model that corrupts your domain.

3. **Rich Domain & Value Objects (5-Question VO Heuristic)**
   - Eliminate **Primitive Obsession** (using strings, numbers, raw maps, or lists for domain concepts).
   - Evaluate any candidate attribute or group of attributes with the **5-Question VO Heuristic**:
     1. Does it carry **business semantics** (e.g., Email, Money, Coordinates vs. internal technical ID)?
     2. Does it have **validation or business rules** (e.g., non-negative Money, valid Email)?
     3. Does it have **domain operations** (e.g., Money addition, Temperature conversion)?
     4. Is it **composed of multiple attributes** that belong together for cohesion (e.g., Address, Period, CardDetails)?
     5. Does using a basic primitive create **ambiguity** (e.g., `decimal` for Discount—rate vs. fixed amount)?
   - Enforce **immutability** and **self-validation on creation** (never allow invalid VOs to exist). Prefer battle-tested standard or third-party libraries for generic VOs (money, phone, dates, units), consciously weighing the *Conformist* coupling trade-off. Do **not** share business-rule VOs across Bounded Contexts; only pure technical VOs (URL, Email, Color, Coordinate) are safe to share.

4. **Aggregates, Invariants & Typed Identifiers**
   - **Entities** have lifecycle and unique identity; **Aggregates** group Entities and VOs into an **atomic consistency boundary** governed by an **Aggregate Root** that enforces all **invariants** (rules that must hold at all times).
   - External objects may only reference an Aggregate via its **Root**, and cross-aggregate references must use **Typed ID Value Objects** (e.g., `OrderId`, `CustomerId`)—never direct object-graph pointers or raw interchangeable primitives/UUIDs.
   - Keep transactional mutations scoped to a **single Aggregate**; when multiple Aggregates must coordinate, orchestrate in an **Application Service**—never inside an Aggregate method.
   - Expose immutable **State VOs** (canonical read snapshots) when passing data outward to APIs, templates, or events to prevent **DTO Hell** without leaking mutable domain internals.

5. **Strict Separation of Responsibilities (SRP + Information Expert)**
   - Assign behavior to the class/module that owns the data (**GRASP Information Expert**), **except** for infrastructure concerns (DB, HTTP, email, queues), which stay outside the domain.
   - Keep **Application Services** (stateless use-case orchestrators, transactions, outbound ports), **Domain Services** (stateless multi-aggregate domain policies using Ubiquitous Language), and **Factories** (creation-time logic and complex invariants) strictly separated. Avoid *Kitchen-Sink* framework services.

6. **Clean / Onion / Hexagonal Boundaries & Fitness Safeguards**
   - Enforce the **Dependency Rule**: dependencies point inward. Domain and Application depend on **Ports** (abstractions/interfaces); Infrastructure implements **Adapters** (DB, HTTP, payment gateways, mailers).
   - Do not copy framework tutorial shortcuts (anemic entities, procedural services, controller-to-repository bypass). Counter **software entropy** using automated **architectural fitness tests or boundary linters** tailored to your language.

7. **Clean Code, Naming, Parameters & Explicit Error Design**
   - Use pronounceable, distinguishable, noise-free names following one verb/term per concept.
   - Keep function parameter counts low: `0` ideal, `1` good, `2` acceptable, `3+` → refactor into a **Parameter Object / VO**, **Named Parameters**, or a **Fluent Interface**.
   - Apply **DRY** to *knowledge*, not coincidental syntax—watch identical blocks, repeated conditionals, and parallel algorithms; prefer **Composition ("has-a")** over **Inheritance ("is-a")**.
   - Apply **YAGNI strictly to code, NEVER to analysis or database schemas** (schema refactoring in production is high-risk and disruptive).
   - **Extract `try/catch` blocks** into dedicated helper functions so normal execution, error handling, and orchestration do not mix. Map domain-meaningful failures into the Ubiquitous Language using explicit error channels (Result/Either types or typed/checked exceptions per language). **Never parse exception message strings** to drive control flow.

8. **Contract Governance & Evolutionary Architecture**
   - **Never break consumers** on North-South (external) APIs or Integration Events: apply **Postel's Law** (conservative in what you send, liberal in what you accept), prefer **Contract-First** (OpenAPI / AsyncAPI), use consumer-driven contract tests, and deprecate with a clear **sunset date** before removing breaking versions.
   - Separate internal **Domain Events** (immutable past-tense facts emitted by Aggregates to uphold OCP) from external **Integration Events** (versioned *Published Language* contracts).
   - Adopt **CQRS** gradually when transactional DDD Aggregate models become inefficient for read/reporting queries (no Event Sourcing required upfront).
   - Default to a **Modular Monolith** (*Monolith First*) with explicit module APIs and hidden internals. Adopt **Microservices** only when the cost of coupling or resource contention exceeds operational complexity; solve **Dual Writes** with **Transactional Outbox** (never 2PC on modern brokers) and migrate legacy systems incrementally with **Strangler Fig**.

---

## Step-by-Step Operational Workflow

Follow this 5-step sequence when designing a feature, refactoring brownfield code, or conducting an architecture review:

### Step 1: Establish Context, Ubiquitous Language & Safety Net
1. Identify whether the task is **brownfield** or **greenfield** and locate the target **Bounded Context** and **Subdomain** criticality (*Core*, *Supporting*, or *Generic*).
2. Audit names against the **Ubiquitous Language**: eliminate abbreviations, Hungarian/type noise, and inconsistent verbs (`get` vs `fetch`); flag **polysemous** terms indicating split contexts.
3. Before modifying existing code, verify **regression/integration tests** exist for the external behavior. If missing, write characterization tests first.

### Step 2: Place Changes at the Right Abstraction Level & Boundary
1. Select the appropriate **Context Mapping** pattern for cross-context or external dependencies (prefer **ACL** when upstream models are untrusted/unaligned; see [references/02-strategic-ddd-architecture.md](references/02-strategic-ddd-architecture.md)).
2. Place each artifact in the proper **Hexagonal / Onion** ring:
   - *Domain*: Entities, VOs, Aggregates, Domain Events, Domain Services, Factories, Repository/Port interfaces.
   - *Application*: Application Services / Use Cases, orchestration, transaction boundaries.
   - *Infrastructure / Interface Adapters*: Controllers, Persistence/ORM adapters, External API/Messaging adapters, Mappers.
3. Ensure internal module details stay hidden behind explicit public module boundaries.

### Step 3: Model Domain Tactically
1. Run the **5-Question VO Heuristic** on primitives and attribute clusters; convert qualifying concepts into self-validating, immutable VOs.
2. Define **Aggregate Roots** around true transactional **invariants**; replace cross-aggregate object references and raw IDs with **Typed ID VOs**.
3. Route creation logic to Constructors, **Static Factories**, or **Factories**, and post-creation cross-aggregate rules to **Domain Services**.
4. Keep **Repositories** Aggregate-centric (returning complete, invariant-valid Roots with domain-named queries; no repositories for internal entities).
5. Decouple side effects with **Domain Events**; introduce **State VOs** for stable read snapshots or **CQRS** read projections when query shapes diverge.

### Step 4: Design Contracts, Persistence & Patterns
1. Govern API/Event changes against the **Breaking Change Matrix**; isolate domain models from external payloads via mappers/DTOs and centralized error translation (e.g., RFC 7807 Problem Details).
2. Design database schemas with future extensibility in mind (JSON column vs. EAV vs. Extension Tables) and avoid **Over-Normalization** by embedding VOs where appropriate.
3. Apply targeted **Design Patterns** only to solve concrete smells (e.g., *Chain of Responsibility* or *Extension Objects + Sealed Types* for **Shotgun Surgery** / OCP; *Null Object* for repetitive null checks; *Context Object* for long parameter lists; *Transactional Outbox* for DB + Broker **Dual Writes**; *Strangler Fig* for incremental migration).

### Step 5: Verify Quality, Complexity & Architectural Fitness
1. Run the test suite (unit, integration, contract tests) and verify zero regressions.
2. Inspect **algorithmic & data access complexity** (Big-O): look for $O(n)$ scans missing database indexes ($O(\log n)$), N+1 queries, excessive joins, and **Scalability Offenders** (locks, blocking I/O, stateful instances, chatty calls).
3. Run language-appropriate **architectural fitness checks** (dependency/layer boundaries, no domain-to-infra leaks, no exception-message parsing) and review code size/coupling improvements.

---

## Polyglot Idiom Mapping

Apply the same design concepts idiomatically in any language:

| ESW-009 Concept | TypeScript / JS | Python | Dart / Flutter | Java / Kotlin | C# (.NET) | Go / Rust |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| **Value Object** | `readonly` class / branded type + factory | `@dataclass(frozen=True)` + `__post_init__` | Immutable class + `const`/factory + `==`/`hashCode` | `record` / Kotlin `value class` / `data class` | `readonly record struct` / `record` | Struct with private fields + constructor func |
| **Sealed Hierarchy** | Discriminated union (`type X = A \| B`) | `Union[...]` + `@final` + `match` | `sealed class` + exhaustive `switch` | `sealed interface` / Kotlin `sealed class` | `abstract record` + closed subtypes / `OneOf` | Rust `enum`; Go unexported interface method |
| **Explicit Errors** | Result union (`Ok \| Err`) / typed errors | `Result` / custom Exception hierarchy | Sealed `Result<T, E>` / typed exceptions | Checked/Domain `Exception` hierarchy | `Result<T, Error>` / domain exceptions | `(T, error)` + sentinel/typed errors (`Result<T, E>`) |
| **Ports & Adapters** | Interfaces / TS types + DI | `Protocol` / `ABC` + DI | `abstract interface class` + DI | Interface + Constructor Injection | Interface + DI | Go consumer-side `interface`; Rust `trait` |
| **Fitness Safeguards** | `dependency-cruiser`, ESLint boundaries | `import-linter`, `ruff` | `dart_custom_lint`, workspace packages | `ArchUnit`, `jMolecules` | `NetArchTest` | Go `internal/` packages; Rust crate visibility |

---

## Reference Map (Progressive Disclosure)

Read the relevant reference file when diving deep into a specific area:

- **[references/01-clean-code-refactoring-metrics.md](references/01-clean-code-refactoring-metrics.md)** — Load when refactoring brownfield code, applying SOLID/DRY/YAGNI/Boy Scout Rule, designing naming/parameters, structuring `try/catch` & explicit domain errors, or evaluating complexity/Big-O metrics.
- **[references/02-strategic-ddd-architecture.md](references/02-strategic-ddd-architecture.md)** — Load when defining Ubiquitous Language glossaries, splitting Bounded Contexts (polysemy), prioritizing Core/Supporting/Generic Subdomains, choosing Context Mapping patterns (ACL, OHS, Conformist, etc.), structuring Clean/Onion/Hexagonal layers, setting up architectural fitness rules, or deciding Modular Monolith vs. Microservices.
- **[references/03-tactical-ddd-domain-modeling.md](references/03-tactical-ddd-domain-modeling.md)** — Load when applying the 5-Question VO Heuristic, evaluating VO libraries, designing Aggregates/Roots/Invariants/Typed IDs, distinguishing Factories vs. Domain Services vs. Application Services, designing DDD Repositories & caching, or introducing State VOs, Domain Events, and CQRS.
- **[references/04-design-patterns-apis-evolution.md](references/04-design-patterns-apis-evolution.md)** — Load when governing API/AsyncAPI contracts & versioning (Postel's Law, breaking-change rules), planning extensible DB schemas (JSON vs. EAV vs. Extension Tables), applying ESW-009 Design Patterns (ACL, Chain of Responsibility, Null/Context/Extension Objects, Transactional Outbox, Strangler Fig), or diagnosing Anti-Patterns.
