# Clean Code, Refactoring & Quality Metrics

> **Table of Contents**
> 1. [Balanced Pragmatism & Brownfield Reality](#1-balanced-pragmatism--brownfield-reality)
> 2. [Abstraction Levels, C4 Model & ISO 25010](#2-abstraction-levels-c4-model--iso-25010)
> 3. [Disciplined Refactoring & Safety Net](#3-disciplined-refactoring--safety-net)
> 4. [SOLID Principles & GRASP Information Expert](#4-solid-principles--grasp-information-expert)
> 5. [DRY, Composition vs. Inheritance & YAGNI](#5-dry-composition-vs-inheritance--yagni)
> 6. [Clean Naming & Parameter Ergonomics](#6-clean-naming--parameter-ergonomics)
> 7. [Error Handling & Domain Failure Mapping](#7-error-handling--domain-failure-mapping)
> 8. [Objective Metrics & Big-O Complexity](#8-objective-metrics--big-o-complexity)

---

## 1. Balanced Pragmatism & Brownfield Reality

Software design lives between two unhelpful extremes:
- **Pure Theory:** Over-engineering trivial flows with needless abstractions, slowing delivery.
- **Exacerbated Pragmatism:** Shipping quick hacks with zero boundaries until change becomes economically unviable.

Adopt a **balanced, pragmatic posture**: *"Do what makes the most sense for the team and the project."* Most real-world work happens in **brownfield** systems (existing codebases carrying technical debt, legacy schemas, and production constraints)—**greenfield** projects are the exception. Instead of rewriting from scratch ("big bang" rewrites carry huge risk), evolve existing code safely through disciplined refactoring.

---

## 2. Abstraction Levels, C4 Model & ISO 25010

### Three Abstraction Levels

| Level | Focus | Defines | Artifacts & Examples |
| :--- | :--- | :--- | :--- |
| **Architecture** | High-level system structure | Major components, interactions, tech stack, deployment style | C4 Context & Containers; Monolith vs. Microservices, Event-Driven |
| **Design (Projeto)** | Individual modules & components | Inter-module interactions, object/data models, API/event contracts | UML Class/Sequence diagrams, C4 Components, ER models, OpenAPI/AsyncAPI |
| **Code** | Implementation details | Functions, classes, algorithms, error handling, tests, build scripts | Source files, unit/integration tests, clean functions |

### C4 Model & Diagramming as Code
Use the **C4 Model** to communicate architecture at the right zoom level:
1. **Context:** System boundaries, users/actors, and external systems.
2. **Containers:** Deployable/runnable units (APIs, web apps, workers, databases, message brokers).
3. **Components:** Internal logical building blocks inside a container.
4. **Code:** Optional class/module diagram—only generate automatically or for subtle hotspots.

Prefer text-based diagram-as-code formats (**PlantUML**, **Mermaid**, **ContextMapper CML**) versioned alongside source code so diagrams evolve in PRs instead of rotting in wikis.

### ISO 25010 Alignment
Every discipline targets specific **ISO 25010** software quality characteristics:
- **Clean/Hexagonal Architecture** → *Compatibility* (Interoperability) & *Maintainability* (Modularity).
- **Tactical DDD** → *Maintainability* (Reusability, Modularity).
- **Clean Code** → *Maintainability* (Testability, Modifiability, Analysability) + **LLM-friendliness** (clear, local, expressive code helps both humans and AI agents reason accurately).

---

## 3. Disciplined Refactoring & Safety Net

> *"Refactoring is a disciplined technique for restructuring an existing body of code, altering its internal structure without changing its external behavior."* — Martin Fowler

- **Code Smells:** Surface indicators of deeper structural problems (e.g., Primitive Obsession, Shotgun Surgery, God Object, long parameter lists, duplicated conditionals).
- **Mandatory Safety Net (Regression Tests):**
  - Never refactor blind. Verify external behavior using automated **regression / integration tests** before and after every structural step.
  - **Golden Rule:** If tests do not exist yet, **write characterization/integration tests first** before changing the internal design.
- **Boy Scout Rule (*Regra do Escoteiro*):** Code degrades naturally over time. Always leave touched files cleaner than you found them via small, safe increments (extract a helper, simplify a branch, remove duplication, tighten a name).
- **Encapsulation:** No class or module should depend on the internal implementation details of another—expose behavior, hide internal state and data structures.

---

## 4. SOLID Principles & GRASP Information Expert

### SOLID Summary

| Principle | Core Rule | Practical Effect |
| :--- | :--- | :--- |
| **SRP** (Single Responsibility) | A module/class should have only **one reason to change** (one actor/axis of change). | Prevents fragile classes that mix pricing, persistence, validation, and external API orchestration. |
| **OCP** (Open/Closed) | Open for **extension**, closed for **modification**. | Add new behaviors by adding new implementations (handlers, strategies, subscribers) instead of editing central `if/switch` chains. |
| **LSP** (Liskov Substitution) | Subtypes must be transparently substitutable for their base types. | Avoid anomalous overrides or throwing "not supported" in subclasses; use inheritance for behavioral substitutability, never merely for code reuse. |
| **ISP** (Interface Segregation) | Split "fat" interfaces into small, focused contracts. | Clients depend only on the methods/data they actually use, reducing coupling and simplifying test doubles. |
| **DIP** (Dependency Inversion) | Business logic depends on **abstractions (contracts)**, not concrete implementations. | Abstractions change far less often than infrastructure details; wire concretes via Dependency Injection. |

### GRASP Information Expert (with Architectural Boundary)
- **Rule:** Assign a responsibility to the class/entity that holds the information needed to fulfill it (e.g., `Order` computes its own total from its `OrderItems`).
- **Crucial Exception — Infrastructure:** Even if an entity holds the data required to call an external service (e.g., a payment payload holds card/PIX fields), **do not put network, DB, or broker calls inside domain objects**. Sending messages to the outside world is an **infrastructure responsibility** handled via Ports & Adapters.

---

## 5. DRY, Composition vs. Inheritance & YAGNI

### DRY (Don't Repeat Yourself)
> *"Every piece of knowledge must have a single, unambiguous, authoritative representation within a system."* — Hunt & Thomas

Not all duplication is copy-pasted lines. Watch for **three forms**:
1. **Identical code blocks:** Exact or near-exact snippets repeated across functions.
2. **Repeated conditionals:** Same `if/switch` type-dispatch scattered in multiple places → replace with polymorphism / sealed types / strategy.
3. **Similar algorithms:** Functions sharing the same skeleton with slightly different steps → parameterize or extract shared template/higher-order helper.

*Caution:* Do not merge two pieces of code that merely *look* identical today if they represent **different domain concepts** in different Bounded Contexts (incidental duplication evolves independently).

### Composition vs. Inheritance
- **Semantics:** Inheritance = **"is-a"**; Composition = **"has-a"** (e.g., a Controller *has a* Mapper, it *is not* a Mapper).
- **Coupling:** Inheritance creates the **strongest coupling** possible between parent and child and is restricted to single inheritance in many languages.
- **Preference:** Default to **Composition** to combine behaviors flexibly without fragile base-class hierarchies.

### YAGNI ("You Ain't Gonna Need It")
- **What YAGNI IS:** Do not write speculative code, unused abstractions, or "just-in-case" features. **Unused code = technical debt.** Code is relatively easy to change later when real requirements arrive.
- **What YAGNI is NOT:** YAGNI applies to **code, NEVER to analysis or database schemas**. Skipping domain analysis produces brittle models and un-evolvable APIs. Database schemas hold the company's most valuable asset—production data—and schema refactoring is slow, risky, and hard to roll back. Always analyze extensibility requirements with domain/business analysts before locking down schemas or public contracts.

---

## 6. Clean Naming & Parameter Ergonomics

### Meaningful Naming Rules
- **Pronounceable & Searchable:** Replace cryptic abbreviations (`DtaRcrd102`, `genymdhms`) with clear domain names (`Customer`, `generatedAt`).
- **Distinguishable:** Avoid meaningless synonyms (`ProductInfo` vs. `ProductData`, `UserHelper`—*helps with what?*).
- **Zero Noise & No Type Encoding:** Drop Hungarian notation (`sName`, `iCount`, `listItems`) and redundant class context inside attributes (`Phone.phoneNumber` → `Phone.number`).
- **One Term per Concept:** Never mix `get`, `fetch`, `retrieve`, and `load` inconsistently for the same repository/lookup semantic.
- **Audience-Appropriate:** Use technical pattern names (`Observer`, `Queue`, `Job`, `Repository`) for developers and **Ubiquitous Language** terms for business concepts.

### Parameter Ergonomics
- **Ideal argument counts:**
  - `0` arguments → Ideal
  - `1` argument → Good
  - `2` arguments → Acceptable
  - `3+` arguments → Code smell → group cohesive arguments into a **Parameter Object / Value Object** (e.g., `(x, y, radius)` → `(Point center, radius)`).
- **Positional vs. Named Parameters:** Positional parameters require callers to memorize order. In languages supporting **named parameters** (Python, Dart, Kotlin, C#, Swift), prefer them for multi-argument calls; in languages without them (Java, JS/TS positional calls, Go), use **Parameter Objects** or **Fluent Interfaces** (method chaining returning `this`/builder) for clarity—ensuring intermediate states cannot be left invalid.

---

## 7. Error Handling & Domain Failure Mapping

### Extract `try/catch` Blocks
Mixing `try/catch` machinery with business steps obscures intent and violates single-level-of-abstraction. Separate into three focused functions:
1. **Orchestrator:** Calls the error-handling wrapper.
2. **Error Wrapper (`try/catch`):** Catches infrastructure/technical errors and translates or logs them.
3. **Action (`do...`):** Executes the happy-path logic cleanly without error boilerplate.

### Exceptions vs. Result/Tuple Returns

| Aspect | Exceptions (Typed/Checked & Unchecked) | Result / Error-Tuple Returns (`Result<T, E>`, `(T, error)`) |
| :--- | :--- | :--- |
| **Control Flow** | Implicit unless checked/typed in signature; cleaner happy path. | Explicit in return type; more verbose at call sites. |
| **Type System** | Unchecked exceptions sit outside function types; checked exceptions appear in signatures. | Error paths are first-class in the type system; compiler forces handling. |
| **Propagation** | Automatic stack unwinding (manual rethrow/declaration for checked). | Explicit propagation (`?`, `if err != nil`, `flatMap`). |
| **Best Fit** | Languages with idiomatic exception hierarchies (Java, C#, Python, JS) when failures are exceptional or explicitly modeled via checked/typed exceptions. | DDD-pure failure modeling and languages built around explicit returns (Rust, Go, TypeScript Result patterns, Dart sealed Results). |

Whichever mechanism your language uses, **make domain failure modes explicit**—never swallow errors silently or rely on undocumented runtime exceptions for expected business rejections.

### Domain Failure Mapping & Strict Anti-Parsing Rule
Classify every failure in a **Failure Mapping Table** before coding:

| Failure Scenario | Has Domain Value? | Handling Strategy |
| :--- | :--- | :--- |
| Resource not found / Connectivity timeout / Generic fallback | **No** (technical/infrastructure) | Translate at adapter/boundary to generic/infrastructure error (`ResourceNotFound`, `PartnerOffline`, HTTP 404/503/500). |
| Insufficient funds / Expired offer / Invalid invariant | **Yes** (business rule) | **Incorporate into Ubiquitous Language** as an explicit domain failure (`ExpiredPackageError`, `ChargeFailedError`) and translate centrally at the API/UI boundary (e.g., RFC 7807 Problem Details). |

> **Non-Negotiable Rule:** **NEVER parse exception message strings** (e.g., `if (err.message.includes("declined"))`) to decide control flow or HTTP status codes. Message text is for humans/logs and breaks silently; always discriminate by **explicit error types, codes, or sealed variants**, and enforce this via automated architectural tests or lint rules where possible.

---

## 8. Objective Metrics & Big-O Complexity

Measure the impact of refactorings objectively rather than relying on intuition alone (alongside subjective readability—*"WTFs per minute"*):

- **RLOC / SLOC (Lines of Code):** Tracks bloat inside classes and services after responsibilities are extracted.
- **Structural Complexity (ClTCi / Cyclomatic / Cognitive Complexity):** Counts branches, call fan-out, and I/O parameters; spikes signal God Objects or missing abstractions.
- **Coupling Factor (CF):** Ratio of actual inter-module/class dependencies to total possible dependencies; architectural refactorings should lower or localize coupling.
- **Cohesion Metrics (LCOM):** *Caveat:* Lack of Cohesion of Methods (measuring shared field access across methods) is **notoriously imprecise** (e.g., simple getters/constructors or pure stateless services skew LCOM). Never optimize LCOM blindly at the expense of clean design.
- **Asymptotic Complexity (Big-O) & Data Access:**
  - Recognize **$O(n)$** linear scans (in-memory loops or full-table DB scans) vs. **$O(\log n)$** indexed lookups.
  - Watch query counts, N+1 queries, and missing database indexes whenever a business rule queries historical or relational data.
