# 03 - Architecture, Spring Modulith & ArchUnit Governance

## Table of Contents
- [1. Onion / Hexagonal Architecture (Ports & Adapters)](#1-onion--hexagonal-architecture-ports--adapters)
- [2. Dependency Injection: Strict Constructor Injection](#2-dependency-injection-strict-constructor-injection)
- [3. Anti-Corruption Layer (ACL), Chain of Responsibility & Conditional Beans](#3-anti-corruption-layer-acl-chain-of-responsibility--conditional-beans)
- [4. Spring Modulith & jMolecules DDD Rules](#4-spring-modulith--jmolecules-ddd-rules)
- [5. ArchUnit: Architecture as Code](#5-archunit-architecture-as-code)
- [6. Canonical ArchUnit & Modulith Test Suite](#6-canonical-archunit--modulith-test-suite)

---

## 1. Onion / Hexagonal Architecture (Ports & Adapters)

In enterprise Spring Boot applications, avoid flat `controller -> service -> repository` trees that turn `@Service` classes into "kitchen-sink" scripts. Enforce the **Dependency Rule**: all dependencies point inward toward `domain`:

```text
[ Infrastructure / Interface Adapters ]  (REST Controllers, OpenAPI Delegates, JPA Adapters, ACLs, Mail)
                 │ (implements Ports / calls Application Services)
                 ▼
[ Application Layer ]                    (Use-case orchestrators, @Transactional, Outbound Ports)
                 │ (orchestrates)
                 ▼
[ Domain Core ]                          (Aggregate Roots, Entities, VOs, Typed IDs, Domain Services, Repository Ports)
```

### Strict Rules of Engagement
1. **Controllers / OpenAPI Delegates** must NEVER access Repositories directly. They call Application Services and map DTOs via MapStruct.
2. **Application Services** orchestrate use cases, manage transactions, and invoke **Ports** (interfaces)—never concrete external SDKs.
3. **Domain** contains business invariants, Value Objects, Factories, Domain Services, Domain Events, and Repository interfaces. It never imports Spring Web (`@RestController`, `ResponseEntity`) or external SDKs (Stripe, partner HTTP DTOs).
4. **Infrastructure Adapters** implement Application/Domain Ports and translate external models/errors into Ubiquitous Language.

---

## 2. Dependency Injection: Strict Constructor Injection

### The Anti-Pattern: Field Injection (`@Autowired`)
```java
// ANTI-PATTERN: Field injection
@RestController
public class PacoteController {
    @Autowired
    private PacoteApplicationService service; // Hides dependencies, prevents final fields, breaks pure unit tests
}
```

### The Standard: Constructor Injection with `final` Fields
Spring Boot automatically injects single-constructor beans without requiring `@Autowired`:

```java
@RestController
public class PacoteController {

    private final PacoteApplicationService pacoteService;

    public PacoteController(PacoteApplicationService pacoteService) {
        this.pacoteService = Objects.requireNonNull(pacoteService, "PacoteApplicationService is required");
    }
}
```

---

## 3. Anti-Corruption Layer (ACL), Chain of Responsibility & Conditional Beans

### Anti-Corruption Layer (ACL) for External Systems
When integrating with external partners whose schemas or terminology differ from your Ubiquitous Language (e.g., Stripe, legacy hotel/airline platforms):
1. Define an **Outbound Port** interface in `application.ports` using your Ubiquitous Language (`GatewayPagamentoPort`, `ReservaHospedagemPort`).
2. Implement the **Adapter** in `infrastructure.adapters.<partner>` encapsulating all partner DTOs, HTTP clients, and SDK exceptions.
3. Enforce with ArchUnit that third-party SDK packages (`com.stripe..`, legacy client packages) **may only be accessed inside the dedicated ACL adapter package**.

### Chain of Responsibility (OCP) with Spring `List<Handler>`
Eliminate growing `if/else` or `switch` cascades over partner types by injecting a `List<Handler>` into the Adapter:

```java
public interface ReservaHospedagemHandler {
    boolean suporta(PlataformaHospedagem plataforma);
    LocalizadorReserva reservar(ReservaHospedagemCommand command);
}

@Service
public class ReservaHospedagemAdapter implements ReservaHospedagemPort {
    private final List<ReservaHospedagemHandler> handlers;

    public ReservaHospedagemAdapter(List<ReservaHospedagemHandler> handlers) {
        this.handlers = handlers;
    }
}
```

### `@ConditionalOnProperty` for Swappable Adapters
```java
@Repository
@ConditionalOnProperty(name = "app.repository.type", havingValue = "jpa", matchIfMissing = true)
public class JpaPacoteRepositoryAdapter implements PacoteRepository { ... }
```

---

## 4. Spring Modulith & jMolecules DDD Rules

### Spring Modulith Module Encapsulation
Structure each Bounded Context as a top-level package under the application root:
- By default, Spring Modulith hides all subpackages except the module root (API surface).
- Annotate shared, business-rule-free technical packages (e.g., `common` with `Email`, `Telefone`, ArchUnit layer annotations) with `@ApplicationModule(type = Type.OPEN)` in `package-info.java`.
- Verify module boundaries and zero cyclic dependencies via `ApplicationModules.of(Application.class).verify()`.

### jMolecules Stereotypes & ArchUnit Verification
Annotate domain constructs with **jMolecules** (`@AggregateRoot`, `@Entity`, `@ValueObject`, `@Service`, `@Repository`) or custom meta-annotations, and enforce DDD relationship invariants automatically with `JMoleculesDddRules.all()`.

---

## 5. ArchUnit: Architecture as Code

Use **ArchUnit** inside JUnit 5 to block **software entropy** in CI:
- Enforce Onion/layered dependency direction (`onionArchitecture()` or `layeredArchitecture()`).
- Forbid Controllers from depending on Repositories directly.
- Forbid `@Autowired` field injection (`noFields().should().beAnnotatedWith(Autowired.class)`).
- **Forbid parsing `Throwable.getMessage()`** inside `..application..` and `..controller..` so errors are always handled by explicit exception types.
- **Isolate external SDKs** inside `..infrastructure.adapters..` (ACL enforcement).
- Enforce naming conventions (`*Controller` / `*DelegateImpl`, `*ApplicationService`, etc.).

---

## 6. Canonical ArchUnit & Modulith Test Suite

```java
package br.com.empresa.rental;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.modulith.core.ApplicationModules;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noFields;
import static com.tngtech.archunit.library.Architectures.onionArchitecture;

public class ApplicationArchUnitTest {

    private static JavaClasses importedClasses;

    @BeforeAll
    static void setup() {
        importedClasses = new ClassFileImporter()
                .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                .importPackages("br.com.empresa.rental");
    }

    @Test
    @DisplayName("Garantir fronteiras da Onion Architecture")
    void ensureOnionArchitecture() {
        onionArchitecture()
                .domainModels("..domain.model..", "..domain.event..", "..domain.exception..")
                .domainServices("..domain.service..", "..domain.factory..", "..domain.repository..")
                .applicationServices("..application..")
                .adapter("persistence", "..infrastructure.persistence..")
                .adapter("web", "..infrastructure.controller..", "..infrastructure.mapper..")
                .adapter("external", "..infrastructure.adapters..")
                .withOptionalLayers(true)
                .check(importedClasses);
    }

    @Test
    @DisplayName("Controllers não devem acessar Repositories diretamente")
    void controllersMustNotAccessRepositoriesDirectly() {
        noClasses().that().resideInAPackage("..controller..")
                .should().dependOnClassesThat().resideInAnyPackage("..domain.repository..", "..infrastructure.persistence..")
                .because("Controllers devem interagir exclusivamente com Application Services")
                .check(importedClasses);
    }

    @Test
    @DisplayName("Proibir injeção de campo com @Autowired")
    void noFieldInjection() {
        noFields().should().beAnnotatedWith(Autowired.class)
                .because("Use injeção por construtor com campos private final")
                .check(importedClasses);
    }

    @Test
    @DisplayName("Proibir parseamento de getMessage() em camadas de aplicação e controller")
    void mustNotParseExceptionMessages() {
        noClasses().that().resideInAnyPackage("..application..", "..controller..")
                .should().callMethod(Throwable.class, "getMessage")
                .because("Discrimine falhas por tipos explícitos de exceção, nunca parseando mensagens")
                .check(importedClasses);
    }

    @Test
    @DisplayName("Verificar fronteiras de módulos Spring Modulith")
    void verifyModulithBoundaries() {
        ApplicationModules.of(Application.class).verify();
    }
}
```
