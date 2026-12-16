# Tactical DDD & Domain Modeling

> **Table of Contents**
> 1. [Entities vs. Value Objects](#1-entities-vs-value-objects)
> 2. [The 5-Question Value Object Heuristic](#2-the-5-question-value-object-heuristic)
> 3. [VO Libraries, Sharing & Impedance Mismatch](#3-vo-libraries-sharing--impedance-mismatch)
> 4. [Invariants, Aggregates & Typed Identifiers](#4-invariants-aggregates--typed-identifiers)
> 5. [Aggregate Creation: Constructors vs. Factories](#5-aggregate-creation-constructors-vs-factories)
> 6. [State VOs (Eliminating DTO Hell)](#6-state-vos-eliminating-dto-hell)
> 7. [Application Services vs. Domain Services](#7-application-services-vs-domain-services)
> 8. [Repositories & Read Caching](#8-repositories--read-caching)
> 9. [Domain Events, Integration Events & CQRS](#9-domain-events-integration-events--cqrs)

---

## 1. Entities vs. Value Objects

| Characteristic | Entity | Value Object (VO) |
| :--- | :--- | :--- |
| **Identity** | Defined by a **unique identity** (ID), not its attributes. | Defined solely by the **combination of its attribute values**. |
| **Mutability** | Mutable across its lifecycle while remaining the same entity (e.g., a Customer changes address/email). | **Strictly immutable**—changing a value means creating a new VO instance. |
| **Equality** | Compared by **ID** (`a.id == b.id`). | Compared structurally by **all attributes** (`a.equals(b)`). |
| **Lifecycle** | Created, updated, persisted, archived/deleted independently. | Exists **only in the context of an Entity/Aggregate**. |
| **Validity** | Enforces invariants across state transitions. | **Self-validating at construction**—an invalid VO must be impossible to instantiate. |

---

## 2. The 5-Question Value Object Heuristic

To eliminate **Primitive Obsession** (including raw maps, dictionaries, or untyped lists used for domain concepts), test every candidate attribute or attribute cluster with these **5 questions**. If **any** answer is meaningfully **Yes**, model it as a Value Object (ignore fields that already have rich, unambiguous domain types like enums or calendar dates):

| Heuristic Question | Yes → Use a Value Object | No → Keep Simple / Opaque Type |
| :--- | :--- | :--- |
| **1. Does it carry business semantics?** | `Email`, `Money`, `GeoCoordinates`, `OrderId` | Internal synthetic row/trace IDs with no domain meaning |
| **2. Are there validation or business rules?** | `Email` must contain `@`; `Money` cannot be negative; `Seat` matches pattern | Free-text user comment with no domain constraints |
| **3. Are there domain operations on it?** | `Money.add()`, `Period.contains(date)`, `Percentage.applyTo(price)` | A person's `name` with no domain math/logic |
| **4. Is it composed of multiple cohesive attributes?** | `Address` (street, zip, number), `DateRange` (start, end), `CardDetails` (number, cvc, expiry) | Single independent scalar with no grouping benefit |
| **5. Does a basic primitive cause ambiguity?** | `Decimal` for Discount (is it `15%` or `$15`?) → `Percentage` vs. `Money`; `int` for Duration (days or hours?) → `Period`/`Duration` | Meaning is completely unambiguous from context |

---

## 3. VO Libraries, Sharing & Impedance Mismatch

### Standard & Third-Party Libraries for Generic VOs
Prefer well-tested standard library types (`Duration`, `Period`, `LocalDate`, `Decimal`) or established domain libraries (e.g., `libphonenumber` for phones, JSR-354/Money libraries, unit-of-measure libraries) over hand-rolling complex standards.

**Trade-off Analysis:**
- **Pros:** *Maintainability* (less code to maintain), *Functional Correctness* (edge cases & standards handled), *Interoperability* (libraries compose cleanly).
- **Cons:** *Analysability*—external types can leak foreign naming into your Ubiquitous Language (a **Conformist** relationship). Accept this trade-off when a mature standard library exists; wrap or translate if external semantics clash with your core domain.

### Sharing Value Objects Across Bounded Contexts
- **Default Rule:** **Discourage sharing business VOs across Bounded Contexts.** Identical names often hide **polysemy** (different business rules or formats per context; matching structure today may be pure coincidence). Reuse *within* a Bounded Context is strongly encouraged.
- **Exception:** Pure **technical VOs** with universal, unambiguous meaning and **zero context-specific business rules** (`Email`, `URL`, `Color`, `GeoCoordinate`) may be shared safely. (Remember: a *Shared Kernel* only exists when *domain rules* are shared.)

### OOP vs. Relational Impedance Mismatch & Over-Normalization
- Breaking every composite concept into separate SQL tables causes **Over-Normalization**: excessive `JOIN`s, multi-table writes, higher deadlock probability, and slow reads.
- **Solution:** Model rich, cohesive VOs in code, and **embed/flatten** their columns directly into the owning Aggregate's table (or serialize via type converters) so object cohesion does not force artificial database tables.

---

## 4. Invariants, Aggregates & Typed Identifiers

### Invariants vs. Input Validation
- **Invariants** are business rules that **must always hold true** throughout an object's life (e.g., *price must be positive*, *a booking period cannot start in the past*, *available stock cannot go below zero*). They live inside the **Domain** (Aggregate Root / VO), acting as guards on every state mutation.
- **Validation** often checks format/presence at boundaries (API schema, UI forms, infrastructure constraints).
- *Pragmatic Golden Rule:* Put true business invariants inside the domain so no caller can ever put an Aggregate into an invalid state; keep transport/syntax checks at the boundary.

### Aggregates & Aggregate Roots
An **Aggregate** is a cluster of Entities and Value Objects treated as a **single atomic unit of consistency** to guarantee invariants:
1. **Aggregate Root:** The sole public entry point (dominant Entity naming the Aggregate). All external modifications go through methods on the Root (never expose mutable internal lists/entities directly—return unmodifiable views or copies).
2. **Single-Aggregate Transaction Rule:**
   - *Purist view:* Never modify more than one Aggregate in a single transaction/request.
   - *Pragmatic view:* When multi-aggregate coordination is unavoidable, orchestrate it in an **Application Service**—**never** inside an Aggregate method.
3. **Cross-Aggregate References via Typed ID VOs:**
   - Aggregates must **never** hold direct object-graph references to other Aggregates (prevents loading huge graphs and violating consistency boundaries).
   - Reference other Aggregates **only by ID**, and wrap IDs in **Typed ID Value Objects** (e.g., `CustomerId`, `PackageId`, `OrderId`):
     - Prevents silent argument-swap bugs (`orderId` cannot be passed where `customerId` is expected).
     - Centralizes ID parsing, validation, and formatting.
     - Makes domain signatures self-documenting.

---

## 5. Aggregate Creation: Constructors vs. Factories

Choose creation complexity intentionally at the Aggregate Root:

| Creation Complexity | Mechanism | When to Use |
| :--- | :--- | :--- |
| **Simple** | **Constructor** | Few attributes, trivial self-contained invariants. |
| **Medium** | **Static Factory Method** (on Root/VO) | Needs expressive naming (`Period.ofDays(7)`), caching/pooling, returning subtypes, or explicit error/Result types when constructors cannot return errors cleanly. |
| **Complex** | **Dedicated Factory** (class/component) | Complex conditional construction, multi-aggregate invariant checks, or needs to query Domain Services / Repositories during creation. |

> **Factory vs. Domain Service Golden Rule:**
> - If the logic is needed **to create** a valid Aggregate → **Factory**.
> - If the logic operates **after creation** across multiple Aggregates → **Domain Service**.

---

## 6. State VOs (Eliminating DTO Hell)

**DTO Hell** happens when a codebase accumulates dozens of slightly different DTO classes representing the same underlying entity just to obey "never pass domain entities across layers."

**Mitigation — Canonical State VOs:**
- Give each Aggregate an immutable **State VO** (e.g., `OrderState` / snapshot record) representing its full read-only state.
- Safe to pass outward to API mappers, email/template renderers, and event builders without exposing mutable Aggregate internals or risking unguarded state changes outside the Application Service.
- *(Note: State VOs provide a clean read snapshot of a write Aggregate—do not confuse them with full CQRS read models.)*

---

## 7. Application Services vs. Domain Services

Never dump everything into generic framework "Service" classes (*Kitchen-Sink* anti-pattern):

| Aspect | Application Service (Use Case) | Domain Service | Framework "Kitchen-Sink" Service |
| :--- | :--- | :--- | :--- |
| **Primary Purpose** | Orchestrate an end-to-end **use case** | Encapsulate **pure domain rules** spanning multiple Aggregates | Arbitrary bucket for whatever a developer puts there |
| **Business Rules?** | **No** — only workflow sequencing | **Yes** — pure domain policy/calculation | Mixed arbitrarily |
| **External World?** | **Yes** — calls outbound ports (email, APIs, brokers) | **No** — zero infrastructure or I/O | Frequently mixes DB, HTTP, and rules |
| **Holds State?** | **No** | **No** | No (or accidental mutable state) |
| **Repositories?** | **Yes** — loads & persists Aggregate Roots | **Yes** — read-only lookups needed for rules | Unrestricted |
| **Typical Anti-Pattern** | Embedding business rules inside orchestration | Leaking DB/HTTP/framework calls into domain | Becomes a 2,000-line God Service |
| **Mental Model** | **Workflow Orchestrator** | **Stateless Policy / Rule Engine** | Bag of procedural scripts |

---

## 8. Repositories & Read Caching

### DDD Repository vs. Generic ORM/CRUD Repository

| Aspect | DDD Repository | Generic ORM / CRUD Repository |
| :--- | :--- | :--- |
| **Abstraction** | **Collection-oriented** (`add`, `get`, `remove`) for **Aggregate Roots only** | Table/persistence-oriented generic CRUD |
| **Internal Entities** | **Forbidden** — internal entities are loaded/saved only through their Root | Exposes repositories for child tables directly |
| **Query Style** | Expressed in **Ubiquitous Language** (e.g., `countEligibleOrdersSince(...)`) | Generic filters, ad-hoc projections, leaking SQL/ORM details |
| **Invariant Guarantee** | Always returns **complete, invariant-valid Aggregates** | Can return partial projections or uninitialized relations |

### Read Optimization & Volatility Taxonomy
- Classify Aggregates by **read/change volatility** (from *low volatility* like Locations/Partners/Catalogs to *high volatility* like Orders/Bookings).
- Low-volatility Aggregates are prime candidates for **local in-memory or second-level caching** to slash repeated DB roundtrips.
- Pay attention to fetch strategies (eager vs. lazy) for Aggregate internals so loading a Root does not trigger N+1 queries or blow up query counts.

---

## 9. Domain Events, Integration Events & CQRS

### Domain Events vs. Integration Events
Embedding side effects directly inside a use-case method (e.g., calling notification/analytics services inside `placeOrder`) violates **SRP** and **OCP**—every new reaction forces edits to the core workflow.

- **Domain Events:**
  - Immutable **past-tense facts** expressed in Ubiquitous Language (`OrderConfirmed`, `PaymentCaptured`), raised by Aggregates when business state changes.
  - Consumed in-process by decoupled handlers (sending confirmation emails, updating internal projections) so core domain operations stay closed for modification.
- **Integration Events:**
  - External, translated contracts built for **cross-Bounded-Context or cross-service asynchronous communication** (replacing *Shared Kernels* with a *Published Language*).
  - Versioned and documented formally (e.g., **AsyncAPI**), decoupled from internal domain refactors.

### CQRS (Command Query Responsibility Segregation)
DDD Aggregates are optimized for **transactional write consistency**, not complex reporting or historical queries.
- **CQRS** (Greg Young, grounded in Bertrand Meyer's CQS) separates **Commands** (state-mutating write operations through Aggregates) from **Queries** (read-optimized models, audit/temporal views, SQL views, or projections).
- **Gradual Adoption:** You **do not** need Event Sourcing, separate databases, or message brokers to adopt CQRS—start within the same database/process wherever Aggregate shapes hurt read performance.
