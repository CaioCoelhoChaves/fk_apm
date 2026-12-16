# Strategic DDD & Evolutionary Architecture

> **Table of Contents**
> 1. [Strategic vs. Tactical DDD](#1-strategic-ddd-vs-tactical-ddd)
> 2. [Ubiquitous Language, Glossary & Polysemy](#2-ubiquitous-language-glossary--polysemy)
> 3. [Bounded Contexts & Subdomains](#3-bounded-contexts--subdomains)
> 4. [Context Mapping & Integration Patterns](#4-context-mapping--integration-patterns)
> 5. [Architectural Styles & Concentric Boundaries](#5-architectural-styles--concentric-boundaries)
> 6. [Monoliths, Scalability Offenders & Modular Monoliths](#6-monoliths-scalability-offenders--modular-monoliths)
> 7. [Software Entropy & Architectural Fitness Safeguards](#7-software-entropy--architectural-fitness-safeguards)
> 8. [Microservices vs. Modular Monolith Decision Guide](#8-microservices-vs-modular-monolith-decision-guide)

---

## 1. Strategic DDD vs. Tactical DDD

| Aspect | Strategic DDD | Tactical DDD |
| :--- | :--- | :--- |
| **Focus** | **What** to build and how to partition the problem space | **How** to build the model cleanly inside a boundary |
| **Nature** | Sociotechnical (domain alignment, team topology) | Technical (code constructs & invariants) |
| **Goal** | Divide complex domains into clear, loosely coupled contexts | Build rich, expressive, maintainable models enforcing business invariants |
| **Key Constructs** | Ubiquitous Language, Bounded Contexts, Context Mapping, Subdomains | Entities, Value Objects, Aggregates, Repositories, Domain/Application Services, Factories, Domain Events |

---

## 2. Ubiquitous Language, Glossary & Polysemy

The **Ubiquitous Language** (*"everywhere"*) is the shared vocabulary uniting domain experts, analysts, and developers—and it **must appear verbatim in code** (modules, classes, methods, parameters, events, DB schemas).

### Glossary Standard
Maintain a lightweight glossary capturing four columns:
1. **Term** (canonical name)
2. **Definition** (clear, unambiguous business meaning)
3. **Related Terms** (each must also exist in the glossary)
4. **Usage Example** (a realistic business sentence using the term)

**Guidelines:**
- Mapping to code is **not 1:1**: a glossary term may manifest as a class, a Value Object, a parameter, or a method.
- What matters is **consistency**: never mix synonyms like `SKU` and `productCode` in the same context.
- **No Polysemy:** Within one Bounded Context, **1 Term = 1 Meaning**.
  - *Diagnostic:* If "Order" means *purchase intent with discounts* to Sales, *pick-and-pack items* to Fulfillment, and *invoiced tax record* to Accounting—or "Reservation Locator" has incompatible formats across partners—you have **multiple Bounded Contexts**, not one overloaded class.

---

## 3. Bounded Contexts & Subdomains

### Bounded Contexts
- A **Bounded Context** is a **logical boundary** (not necessarily a separate microservice or repo) within which a domain model and its Ubiquitous Language are strictly consistent and valid.
- In a monolith, Bounded Contexts map to isolated **modules, packages, or namespaces**.
- Bounded Contexts and Ubiquitous Language are refined **iteratively and simultaneously** as domain understanding deepens.

### Subdomains (Orthogonal to Bounded Contexts)
Subdomains classify problems by **business value**, explaining why **architectures are naturally uneven** (some parts need rich DDD; others are simple CRUD):

| Subdomain Type | Role | Design Investment | Examples |
| :--- | :--- | :--- | :--- |
| **Core** | Differentiating business logic that drives competitive advantage | **Maximum** (rich DDD, Aggregates, Invariants, comprehensive tests) | Pricing/discount engine, credit scoring, booking engine |
| **Supporting** | Business-specific rules that assist the Core | **Moderate** (clean modular code, light domain modeling) | Product catalog management, partner onboarding |
| **Generic** | Solved, non-differentiating commodity problems | **Minimal** (off-the-shelf libraries, SaaS, simple adapters) | Authentication, address/ZIP lookup, email delivery |

*Note:* You do not need to create separate packages for subdomains—use this taxonomy to **categorize Aggregates** and invest engineering rigor where it pays off.

---

## 4. Context Mapping & Integration Patterns

**Context Maps** formalize relationships and dependencies between Bounded Contexts, turning implicit coupling into explicit contracts.

### Relationship Dynamics
- **Mutually Dependent:** Both contexts must coordinate releases; changes impact both.
- **Upstream / Downstream:** Changes in *Upstream* impact *Downstream*; *Downstream* changes do not impact *Upstream*.
- **Free (Separate):** Changes in one have zero impact on the other.

### Nine Integration Patterns & Decision Matrix

| Condition / Situation | Pattern | Rationale |
| :--- | :--- | :--- |
| External/upstream model is **unaligned and you do not control/trust it** | **Anti-Corruption Layer (ACL)** | Translates external concepts/formats into your Ubiquitous Language so external quirks never corrupt your domain. |
| Fast integration needed and upstream models are aligned | **Conformist** | Downstream adopts upstream model directly—simplest, but leaves downstream domain coupled/awkward. |
| You depend on another internal team's context and can negotiate | **Customer / Supplier** | Formalizes roadmap collaboration; upstream prioritizes downstream needs. |
| Two contexts share a cohesive subset of domain rules & schemas | **Shared Kernel** | Prevents duplication, **but** requires joint consent for every change; eliminate before splitting into microservices. |
| Two contexts must evolve together or fail together | **Partnership** | Mutual delivery responsibility and synchronized interface evolution. |
| One context serves many consumers stably | **Open Host Service (OHS) + Published Language** | Exposes a stable, versioned API/event contract (OpenAPI, AsyncAPI, industry standards). |
| Contexts have no meaningful intersection | **Separate Ways** | Avoids unnecessary integration and coupling altogether. |
| Legacy tangle with mixed models and broken boundaries | **Big Ball of Mud** | Quarantine it; never let its mess leak into clean Bounded Contexts (wrap with ACL). |

---

## 5. Architectural Styles & Concentric Boundaries

### Architectural Styles are Orthogonal
Do not treat architectural styles as mutually exclusive; compose them across **five orthogonal axes**:

| Axis | Scope | Options |
| :--- | :--- | :--- |
| **Deployment Topology** | How the system is split and deployed | Monolith, Modular Monolith, Microservices, SOA, Serverless |
| **Internal Structure** | How each unit organizes code & dependencies | Hexagonal, Clean Architecture, Onion, Layered |
| **Interaction Model** | How components exchange data | Request/Response, Event-Driven (EDA), Pub/Sub, CQRS |
| **Extension Model** | How new capabilities plug in | Microkernel, Plugin, Modular extensions |
| **Data Flow / Ownership** | How data is stored and governed | Shared DB, Database-per-context, Event Sourcing, Data Mesh |

### Concentric Architectures (Hexagonal / Onion / Clean)
All three enforce the **Dependency Rule**: **source-code dependencies point strictly inward toward the Domain**.

- **Domain (Core):** Entities, Value Objects, Aggregates, Domain Events, Domain Services, Repository/Port *interfaces* (no DB/HTTP/framework imports).
- **Application:** Use-case orchestrators (Application Services), transactions, input/output coordination.
- **Infrastructure & Interface Adapters:**
  - *Inbound Adapters:* REST/GraphQL/gRPC controllers, CLI handlers, message consumers, presenters/DTO mappers.
  - *Outbound Adapters:* ORM/SQL repositories, external payment/partner HTTP clients (often wrapped in an ACL), email/template engines, message publishers.
- **Ports & Adapters (Hexagonal):** Domain/Application code calls abstract **Ports**; Infrastructure supplies concrete **Adapters**. During testing, swap adapters for lightweight in-memory fakes/mocks without touching domain logic.

---

## 6. Monoliths, Scalability Offenders & Modular Monoliths

### Monolith Myths vs. Facts
- *"Monoliths are outdated"* → **Myth.** *Monolith First* (Fowler) lets teams discover real boundaries before paying distributed-systems tax.
- *"Features ship faster initially in monoliths"* → **Fact.** Single deployment, local refactoring, zero network serialization overhead.
- *"Monoliths inevitably become spaghetti"* → **Myth.** Messy code comes from missing boundaries and bad practices, not single-process deployment.

### Scalability & the Five Offenders
**Scalability** is the system's ability to **grow under load AND shrink when demand drops** (elasticity drives cost efficiency). Prefer **horizontal scaling** (stateless instances/pods) over **vertical scaling** (expensive oversized machines with ceiling limits).

Nothing about a monolith inherently prevents scaling—watch these **5 Scalability Offenders** in *any* architecture:

| Offender | Symptoms | Mitigation |
| :--- | :--- | :--- |
| **1. Locks / Contention** | Blocked threads, low throughput | Partition data, optimistic concurrency, sharding |
| **2. Synchronous Blocking I/O** | Thread-pool exhaustion, rising latency | Async/non-blocking I/O, queues, background workers |
| **3. Monolithic Shared DB** | Slow queries, lock hotspots across contexts | Read replicas, logical schema/context separation, sharding |
| **4. Stateful Services** | In-memory sessions block horizontal scaling | Make services **stateless**; externalize state (Redis, DB) |
| **5. Chatty Communication** | High network latency & overhead (lethal in microservices) | Coarser-grained APIs, batching, caching |

### Modular Monolith vs. Regular Monolith
A **Modular Monolith** deploys as a single artifact but enforces **module encapsulation** internally:
- **Public API:** Exposed interfaces, commands/queries, DTOs/State VOs, and Integration/Domain Events.
- **Hidden Internals:** Domain entities, repositories, and implementation classes stay private to the module. One module must **never** import another module's internal entities or tables.

---

## 7. Software Entropy & Architectural Fitness Safeguards

- **Software Entropy (Lehman):** Left unchecked, systems naturally decay under urgent bug fixes and shortcuts until maintenance becomes economically impossible.
- **Framework Tutorial Trap:** Official framework tutorials optimize for *quick onboarding*, often promoting anemic models, procedural services, and direct controller-to-DB coupling. Frameworks support clean architecture—you simply have to resist their simplest demo patterns.
- **Automated Architectural Safeguards:** Human code review alone fails under deadline pressure. Automate boundary checks in CI using **architectural fitness tests** suited to your ecosystem:
  - *TypeScript/JS:* `dependency-cruiser`, `eslint-plugin-boundaries`
  - *Python:* `import-linter`, `ruff` custom rules
  - *Dart/Flutter:* `dart_custom_lint`, workspace package isolation
  - *Java/Kotlin:* `ArchUnit`, `jMolecules`
  - *C# (.NET):* `NetArchTest`
  - *Go / Rust:* `internal/` packages (compiler-enforced), workspace crates with `pub(crate)` visibility

**Enforce these rules automatically:**
1. Domain layer never imports Infrastructure, Web, or ORM/framework transport types.
2. Controllers/Handlers never bypass Application Services to access Repositories directly.
3. Modules only depend on other modules' public/open surfaces (no internal entity leaks).
4. Anti-Corruption Layers encapsulate third-party SDK types (e.g., Stripe/ERP clients never leak outside the adapter package).
5. Zero cyclic dependencies between modules/layers.

---

## 8. Microservices vs. Modular Monolith Decision Guide

| Aspect | Modular Monolith | Microservices |
| :--- | :--- | :--- |
| **Deployment** | Single artifact | Independent deployments |
| **Isolation** | Logical (module boundaries) | Physical (process/runtime/DB) |
| **Scaling** | Scales as one unit | Selective per-service scaling |
| **Communication** | Fast in-process calls | Network (HTTP/gRPC/Broker) + serialization + partial failure |
| **Operational Cost** | Low (easy debugging & local testing) | High (CI/CD, distributed tracing, observability, eventual consistency) |

### When NOT to Adopt Microservices
- A single deployable unit is still acceptable for release cadence and team size.
- Performance bottlenecks stem from shared DB queries or blocking I/O (fix with caching, queues, async workers, or **Bulkhead** isolation first).
- One team can evolve the codebase without constant merge/release contention.

### When Microservices Make Sense
- **Resource isolation or independent scaling** is mandatory (performance issues arise from *resource contention*, not merely code structure—everything in one process shares fate).
- The **cost of organizational/runtime coupling exceeds operational complexity**.
- **Granularity Heuristic:** Target **one microservice per Bounded Context**—avoid **Nano-services** (too small, chatty network overhead) and **Distributed Monoliths** (multiple services sharing a DB or requiring lockstep deploys).
