# Design Patterns, Contract Governance & Evolutionary Architecture

> **Table of Contents**
> 1. [API & Event Contract Governance](#1-api--event-contract-governance)
> 2. [Database Schema Evolution & Extensibility](#2-database-schema-evolution--extensibility)
> 3. [ESW-009 Design Patterns Catalog](#3-esw-009-design-patterns-catalog)
> 4. [Anti-Patterns & Code Smells Diagnostic Table](#4-anti-patterns--code-smells-diagnostic-table)

---

## 1. API & Event Contract Governance

Public APIs and Integration Events are **contracts** between producers and consumers (*"We don't break user space"*).

### North-South vs. East-West Communication
- **North-South (External clients ↔ System):** High criticality, strict backward-compatibility, explicit versioning, formal deprecation lifecycle.
- **East-West (Internal service ↔ service):** More lenient when teams coordinate closely, though public contract discipline still prevents cascading breakage.

### API Versioning Strategies

| Strategy | Example | Pros | Cons |
| :--- | :--- | :--- | :--- |
| **URL Path** *(pragmatic default)* | `/v1/packages` | Simple routing & caching; universally understood | Longer URLs |
| **Query Parameter** | `/packages?version=1` | Easy setup & default fallback | Harder proxy/CDN routing |
| **Custom Header** | `Accepts-version: 1.0` | Clean URLs | Proxies/caches may ignore custom headers |
| **Content Negotiation** | `Accept: application/vnd.api.v2+json` | Purest REST semantics | Complex / overkill for most teams |

### Breaking vs. Non-Breaking Change Matrix

| Direction | Requires New Version (Breaking) | Backward-Compatible (Same Version) |
| :--- | :--- | :--- |
| **Request** | Adding a new **required** field; renaming a field; changing field type; removing a field; changing business semantics or auth rules | Adding a new **optional** field; adding an **optional** query parameter |
| **Response** | Renaming a field; changing field type; removing a field; changing HTTP status codes unexpectedly | Performance improvements; bug fixes preserving schema; enriching error details (e.g., RFC 7807 `detail`); **adding a new field** (when consumers are lenient) |

### Postel's Law, Contract-First & Deprecation
- **Postel's Law (Robustness Principle):**
  - *Be conservative in what you send:* only emit documented, agreed-upon fields.
  - *Be liberal in what you accept:* ignore unknown fields on incoming payloads so producers can evolve without breaking consumers.
- **Contract-First vs. Code-First:** Prefer **Contract-First** for public APIs (**OpenAPI**) and asynchronous events (**AsyncAPI**): author the spec first and generate server stubs/delegates and client SDKs, preventing domain internals from accidentally leaking into wire schemas.
- **Consumer-Driven Contract Tests (e.g., Pact):** Consumers publish expected request/response or event contracts; producers verify those expectations against real code in CI.
- **Deprecation Lifecycle:** Mark old versions deprecated → run old & new versions concurrently during a communicated window → announce a clear **sunset date** → monitor traffic until safe → decommission.
- **Boundary DTOs:** Use dedicated transport DTOs + mappers at API boundaries to shield internal domain models from contract churn (*note Fowler's LocalDTO caution: do not add redundant DTO layers internally between every two in-process classes*).

---

## 2. Database Schema Evolution & Extensibility

Production database refactorings operate on live, messy data (legacy corner cases, partial migrations) and must often support **two application versions concurrently** during zero-downtime rollouts. Rollbacks can mean data loss when columns/tables were dropped. **Therefore: NEVER apply YAGNI to database schema design.**

### Extensible Schema Strategies

| Strategy | How It Works | Pros | Cons |
| :--- | :--- | :--- | :--- |
| **JSON / Document Column** | Extra variant attributes stored in a native JSON/JSONB column on the entity row | Very flexible; fast to add new variants; native DB support | Validation lives in app code; complex querying/indexing; can degrade into an unstructured mess without sealed/typed app schemas |
| **EAV (Entity-Attribute-Value)** | Each attribute stored as a separate key-value row | Maximum schema flexibility | Poor query performance; complex SQL; weak relational integrity |
| **Extension Tables** | Separate optional tables linked via FK (1:1 / subtype tables) | Clean schema; preserves relational types & FK integrity | More tables and `JOIN`s on read/write |

*Data Pipelines:* Prefer **ELT** (Extract, Load, Transform inside target DB/warehouse) over traditional **ETL** (transform externally) when leveraging modern database compute scales better than external middleware.

---

## 3. ESW-009 Design Patterns Catalog

### Anti-Corruption Layer (ACL)
- **Context/Problem:** Integrating an external/legacy system whose terminology, formats, and rules differ from your domain directly couples and pollutes your model.
- **Solution:** Introduce an explicit translation boundary (adapter + mappers + partner mapping tables) that converts external payloads/calls into your Bounded Context's Ubiquitous Language behind a clean domain Port.
- **Consequence:** Domain stays pure and resilient to upstream changes at the cost of maintaining the translation layer.

### Chain of Responsibility (Classic & Modified)
- **Context/Problem:** A growing `if/else` or `switch` chain routes requests across multiple providers/strategies, forcing edits to core code for every new case (violating **OCP**).
- **Solution:** Model each case as an independent **Handler** sharing a common interface (`supports(ctx)` / `handle(ctx)`). Compose handlers as an ordered chain or injected list; the sender triggers the chain without knowing concrete handlers.
- **Consequence:** Add new variants by adding a new Handler class (zero edits to existing handlers or orchestrator). Ensure a fallback/unhandled error guard exists at the end of the chain.

### Null Object
- **Context/Problem:** Optional dependencies or missing states return `null`/`None`, forcing repetitive `if (x != null)` defensive checks across callers (*"the billion-dollar mistake"*).
- **Solution:** Implement a concrete object conforming to the same interface that represents "absence" cleanly (e.g., `NoDiscount` returning `0`, `NullLogger` doing nothing, `EmptyBookingTemplateModel`).
- **Consequence:** Eliminates null-check clutter and simplifies callers; only use when absence is an intentional domain state, not a bug to mask.

### Context Object
- **Context/Problem:** Functions accumulate long parameter lists passing execution or calculation data across layers.
- **Solution:** Encapsulate shared execution inputs into a dedicated **Context Object** passed instead of raw parameters.
- **Consequence:** Cleaner signatures and easier evolution—**watch out:** an unbounded Context Object turns into a **God Object** if you don't segregate it!

### Extension Objects / Interfaces + ISP + Sealed Types
- **Context/Problem:** Different variants of a concept (e.g., discount policies, pricing plugins) require different optional capabilities from a Context Object. Putting every capability on one Context interface violates **ISP** and creates a **God Object**.
- **Solution:**
  - Split the Context into small, focused **Capability / Extension Interfaces** (or attachable extensions). Each variant only requests the extension interface it needs.
  - Pair polymorphic variants with **Sealed Types / Discriminated Unions** so the compiler verifies exhaustive handling and prevents unmapped subtypes in serialization.
- **Consequence:** High extensibility (**OCP**) + minimal coupling (**ISP**) + compile-time exhaustiveness.

### Factory Method / Provider
- **Context/Problem:** Domain objects (e.g., VOs or Aggregates) should remain pure and **must not** inject infrastructure or repository dependencies directly. Yet computing or instantiating a specific variant may require external/historical data.
- **Solution:** Define a focused **Provider / Factory Method** abstraction (e.g., `OrderHistoryProvider`) resolved by the Application/Domain Service or Context at runtime, keeping the domain object decoupled from concrete repositories or framework DI containers.

### Transactional Outbox
- **Context/Problem:** Distributed systems must persist state in a relational DB **and** publish an Integration Event to a message broker (Kafka, RabbitMQ, SQS). Doing both separately creates **Dual Writes** (if one fails, state and events diverge). Modern brokers do not support 2PC (Two-Phase Commit).
- **Solution:** Persist the business entity **and** the outgoing Integration Event record inside an **Outbox table within the same local DB transaction**. An asynchronous relay (poller or CDC) reads the Outbox and publishes to the broker, marking events processed.
- **Consequence:** Guarantees atomic local consistency and reliable at-least-once delivery; consumers must handle **idempotency** due to eventual consistency.

### Strangler Fig
- **Context/Problem:** A legacy monolith is costly to maintain, but a "big-bang" rewrite risks long value freezes and catastrophic regressions.
- **Solution:** Place a routing layer (reverse proxy / API Gateway) in front of the legacy system. Incrementally implement new/extracted capabilities in new modules or services and route matching endpoints/paths to them until the legacy code is "strangled" and retired.
- **Consequence:** Continuous production validation and low migration risk, with temporary routing complexity during transition.

### Fluent Interface
- **Context/Problem:** Languages without named parameters suffer from unreadable multi-argument positional calls.
- **Solution:** Return `this` (or next-step builder interfaces) from descriptive configuration methods to simulate named parameters via chaining (`query.forCustomer(id).since(date).build()`). Ensure invalid intermediate states cannot be built/used.

---

## 4. Anti-Patterns & Code Smells Diagnostic Table

| Smell / Anti-Pattern | Diagnostic Symptom | Primary ESW-009 Remedy |
| :--- | :--- | :--- |
| **Primitive Obsession** | Strings/numbers/raw maps represent money, emails, IDs, dates, durations | **5-Question VO Heuristic** → immutable, self-validating Value Objects & Typed IDs |
| **Shotgun Surgery** | Adding one small rule/type forces edits across 6+ files (enums, mappers, schemas, services) | Polymorphic interfaces, **Sealed Types**, **Extension Objects**, **Chain of Responsibility**, extensible DB columns |
| **God Object** | One class/context knows everything, holds 15+ dependencies, breaks unrelated features | Split by **SRP** + **ISP** + Bounded Contexts + Application vs. Domain Services |
| **DTO Hell** | Dozens of near-duplicate DTOs created solely to pass data internally | Canonical immutable **State VOs** for read snapshots; reserve DTOs for external boundaries |
| **Kitchen-Sink Service** | Framework service mixing HTTP logic, SQL queries, emails, and core business math | Separate **Application Services** (orchestration), **Domain Services** (rules), **Adapters** (I/O) |
| **Anemic Domain Model** | Entities are dumb property bags with public setters; all logic lives in services | Move invariants & state transitions into **Aggregate Roots** and **VOs** (*Information Expert*) |
| **Over-Normalization** | Simple reads trigger 10+ queries and 40+ JOINs; multi-table deadlocks | Embed cohesive **Value Objects** into parent Aggregate tables; cache low-volatility reads |
| **Dual Writes** | Saving to DB and calling `broker.publish()` in sequence without atomicity | **Transactional Outbox** pattern |
| **Software Entropy / Rot** | Architecture rules erode silently under deadline pressure | Automated **Architectural Fitness Tests** (ArchUnit, dependency-cruiser, import-linter, NetArchTest) |
| **Exception Message Parsing** | `catch` blocks inspect error message strings to decide behavior or HTTP status | Explicit **Domain Error types / sealed Result variants** + boundary error translator |
