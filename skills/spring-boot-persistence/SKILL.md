---
name: spring-boot-persistence
description: High-performance persistence, database migrations, and Tactical DDD JPA patterns for Spring Data JPA and Hibernate 6 in Spring Boot 3.x+. Use this skill when configuring entities and Aggregate-oriented repositories, mapping Java record Value Objects (@Embeddable/@Embedded/@AttributeOverride), AttributeConverters (Period, libphonenumber, Moneta), extensible JSON columns, Spring Data Auditing, Hibernate Envers (@Audited) temporal CQRS, L2 caching (Caffeine) by read volatility, @DomainEvents, tuning JPA performance (two-phase pagination findIds + findAllById, N+1 prevention), sequential Monotonic ULID keys, @Transactional(readOnly = true), and versioned Liquibase migrations with FK/composite indexes.
allowed-tools: Read,Glob,Grep,Write,Edit,Bash
---

# Spring Boot Persistence & Data Performance

A dedicated guide and operational blueprint for enterprise persistence using **Spring Data JPA**, **Hibernate 6**, **Hibernate Envers**, and **Liquibase** in **Spring Boot 3.x+**.

Combines relational database performance (clustered B+Tree health, two-phase pagination, L2 caching) with Tactical DDD mapping (embedded `record` Value Objects, `AttributeConverter`s, extensible schemas, `@DomainEvents`, and temporal CQRS).

---

## Core Non-Negotiable Standards

1. **Clustered B+Tree Index Optimization (Monotonic ULID)**:
   - Random UUID v4 causes severe B+Tree leaf-node page splits, fragmentation, and random disk I/O under high write volumes.
   - Use sequential **Monotonic ULID** primary keys (`com.github.f4b6a3:ulid-creator`) stored in standard 16-byte UUID / `CHAR(36)` columns with a custom Hibernate `IdentifierGenerator` supporting JDBC batch inserts.
   - See [references/01-persistence-spring-data-jpa.md](references/01-persistence-spring-data-jpa.md).

2. **High-Performance Two-Phase Pagination**:
   - Never combine `join fetch` on `@OneToMany` collections with `Pageable` in a single query (`HHH000104` loads entire tables into JVM memory).
   - Implement the **Two-Phase Query Pattern**:
     1. Paginate IDs at the database index level (`Page<UUID> findIds(Pageable pageable)`).
     2. Batch fetch entities and child collections with `join fetch` using `findAllById(ids)`.
     3. Assemble into `new PageImpl<>(entities, idsPage.getPageable(), idsPage.getTotalElements())`.

3. **Declarative Transaction Boundaries**:
   - Apply `@Transactional` at the **Application Service layer**, never at Controllers or Repositories.
   - Annotate read operations with `@Transactional(readOnly = true)` to disable Hibernate dirty-checking snapshots, reducing heap allocation and CPU overhead.
   - For operations that throw checked domain exceptions, declare `@Transactional(rollbackFor = Exception.class)`.

4. **Value Objects, `AttributeConverter`s & Anti-Over-Normalization**:
   - Avoid breaking every cohesive domain concept into extra SQL tables (over-normalization causes excessive `JOIN`s and multi-table deadlocks). Embed immutable Java `record` Value Objects via `@Embeddable` + `@Embedded` + `@AttributeOverride` (including nested dot notation, e.g. `dadosVoo.numero`).
   - Map standard or third-party VO libraries (`java.time.Period`, `Phonenumber.PhoneNumber`, `MonetaryAmount`) via `@Converter(autoApply = true)` `AttributeConverter`s or `hypersistence-utils`.
   - Keep Repositories **Aggregate-Root-oriented** (no repositories for internal entities) with Ubiquitous Language query names.

5. **Versioned Migrations (Liquibase), Extensible Schemas & Indexing**:
   - `spring.jpa.hibernate.ddl-auto` must be `validate` (or `none`) in production—never `update` or `create-drop`.
   - **Never apply YAGNI to database schemas**: design for safe dual-version rollouts, use **JSON/JSONB columns** (backed by sealed Java types) or **Extension Tables** where variants evolve, manage updates via timestamped Liquibase changesets (`YYYYMMDDHHmmss-<description>.xml`) and `<loadUpdateData>` for CSV data updates.
   - Index every foreign key and high-selectivity filter column (`O(log n)` indexed lookup instead of `O(n)` full-table scan).
   - See [references/02-database-migrations-liquibase.md](references/02-database-migrations-liquibase.md).

6. **Auditing, L2 Caching, `@DomainEvents` & Temporal CQRS**:
   - Embed `@Embedded DadosAuditoria` (`@CreatedDate`, `@LastModifiedDate`, `@EntityListeners(AuditingEntityListener.class)`).
   - Cache low-volatility Aggregates (`Localidade`, `Parceiro`, `Pacote`) in Hibernate **L2 Cache** (e.g., Caffeine/JCache) and tune fetch graphs to minimize queries.
   - Emit domain events from Aggregate Roots via Spring Data `@DomainEvents` / `AbstractAggregateRoot`, and use **Hibernate Envers** (`@Audited`) when temporal/historical CQRS read queries are needed.

---

## Step-by-Step Workflow

### Step 1: Sequential Primary Keys Setup (ULID) & Embedded VOs
1. Add `ulid-creator` dependency (`5.2.0`) and copy `UlidGenerator.java` + `package-info.java` from `assets/templates/` into your persistence/domain package.
2. Annotate entity primary keys with `@Id @GeneratedValue(generator = "ulid_generator")` (or wrap inside a Typed ID `@Embeddable record`).
3. Embed cohesive `record` VOs with explicit column overrides:
   ```java
   @Embedded
   @AttributeOverride(name = "inicio", column = @Column(name = "INICIO_PERIODO_VIAGEM"))
   @AttributeOverride(name = "fim", column = @Column(name = "FIM_PERIODO_VIAGEM"))
   private Periodo periodoViagem;
   ```
4. For third-party VOs (`Period`, `PhoneNumber`), implement an `@Converter(autoApply = true) AttributeConverter<VO, ColumnType>`.

### Step 2: Query Optimization, Two-Phase Pagination & L2 Cache
1. Declare two-phase pagination queries in Aggregate Root repositories:
   ```java
   @Query("select p.id from Pacote p")
   Page<UUID> findIds(Pageable pageable);

   @Query("select distinct p from Pacote p join fetch p.itens where p.id in :ids")
   List<Pacote> findAllWithItensByIdIn(@Param("ids") List<UUID> ids);
   ```
2. Combine in the Application Service under `@Transactional(readOnly = true)`, returning `Page.empty(pageable)` when `idsPage.isEmpty()`.
3. Enable Hibernate L2 Cache (`spring.jpa.properties.hibernate.cache.use_second_level_cache=true`) with Caffeine for low-volatility read-heavy Aggregates.

### Step 3: Liquibase Migrations, Indexing & Auditing
1. Ensure `db.changelog-master.xml` lives in `src/main/resources/db/changelog/`.
2. Create atomic changesets prefixed with UTC timestamps (`YYYYMMDDHHmmss-<description>.xml`).
3. Explicitly create indexes for foreign keys and temporal/filter queries (e.g., `cliente_id`, `pacote_id`, `momento_compra`), and use JSON columns (`@JdbcTypeCode(SqlTypes.JSON)`) for extensible variant payloads.
4. Consult [references/02-database-migrations-liquibase.md](references/02-database-migrations-liquibase.md).

---

## Reusable Asset Templates

- `assets/templates/UlidGenerator.java`: Custom Hibernate `IdentifierGenerator` producing sequential ULIDs and enabling JDBC batch inserts.
- `assets/templates/package-info.java`: Package-level Hibernate `@GenericGenerator` definition.
- `assets/templates/db.changelog-master.xml`: Standard master changelog configuration.

---

## Quick Reference Commands

| Task | Command |
| :--- | :--- |
| **Validate Liquibase changesets** | `./mvnw liquibase:status` |
| **Run persistence slice tests** | `./mvnw test -Dtest=*RepositoryTest` |
| **Verify Hibernate DDL schema** | `./mvnw test-compile` |
