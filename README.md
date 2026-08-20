# knowledgesharing

A Spring Boot 3.5 demo project built for teaching purposes — a minimal car wash appointment API used as a vehicle for walking through JPA mapping, connection pooling, indexing, and the traps that come with them.

The domain is deliberately small. The interesting parts are the configuration and the mapping decisions, not the feature set.

> **Note on layout:** the Maven project lives in a `knowledgesharing/` subdirectory, not at the repository root. Open or `cd` into that folder, not the clone root.

---

## Stack

| Layer | Choice |
|---|---|
| Language | Java 21 |
| Framework | Spring Boot 3.5.0 |
| Web | Spring MVC (`spring-boot-starter-web`) |
| Persistence | Spring Data JPA + Hibernate |
| Database | MySQL 8 |
| Pool | HikariCP, explicitly tuned |
| Validation | Jakarta Bean Validation |
| Boilerplate | Lombok |
| Ops | Spring Boot Actuator |
| Build | Maven, wrapper included |

---

## Setup

### 1. Database

MySQL 8 on **port 3307** (not the default 3306):

```sql
CREATE DATABASE carwash;
```

No table DDL needed — `spring.jpa.hibernate.ddl-auto=update` lets Hibernate create `car_wash` on first startup, including the three declared indexes.

### 2. Credentials

`src/main/resources/application.properties`:

```properties
spring.datasource.url=jdbc:mysql://localhost:3307/carwash
spring.datasource.username=root
spring.datasource.password=root
```

### 3. Run

```bash
cd knowledgesharing
./mvnw spring-boot:run
```

The app listens on **port 8093**. On startup, `DatabaseInfoLogger` dumps connection metadata and pool configuration to the log — database product and version, driver, URL, effective username, autocommit state, transaction isolation level, and every HikariCP setting in force.

That startup dump is the most reusable thing in the repo. It answers "what is my app *actually* connected to and with what settings" without attaching a debugger, and it's the kind of thing worth copying into other projects.

---

## API

One endpoint.

```http
POST /api/carwashes
Content-Type: application/json

{
  "ownerName": "Aspect",
  "carModel": "Honda Civic",
  "licensePlate": "ABC123",
  "washPackage": "PREMIUM",
  "appointmentDate": "2026-09-01 10:00:00"
}
```

Returns `201 Created` with the persisted entity including its generated `id`.

Validation is enforced via `@Valid` — `ownerName`, `carModel`, and `licensePlate` are `@NotBlank`, `washPackage` is `@NotNull`. A violation returns `400`.

There is no GET, PUT, or DELETE. Create is the only operation implemented.

---

## What the demo is illustrating

**Declarative indexing on the entity.** `CarWash` declares three indexes in `@Table`: a unique index on `license_plate`, a composite index on `(owner_name, car_model)`, and a plain index on `appointment_date`. With `ddl-auto=update`, Hibernate creates them, so you can inspect the resulting schema and see how composite index column order maps to query patterns.

**Explicit HikariCP tuning.** Pool name, max size, min idle, idle timeout, connection timeout, max lifetime, and a 60-second leak detection threshold are all set rather than left to defaults. `DatabaseInfoLogger` then reads them back off the live `HikariDataSource` so you can confirm the properties actually took effect — a useful habit, since silently-ignored configuration is a common source of confusion.

**Conditional bean registration.** `DatabaseInfoLogger` is guarded by `@ConditionalOnProperty(name = "app.database.logger.enabled", havingValue = "true")`, so flipping one property removes the bean from the context entirely rather than leaving dead code running.

**Enum persistence.** See below — this one is a trap the repo appears to be setting on purpose.

---

## The enum ordinal trap

`WashPackage` is mapped with no `@Enumerated` annotation, which means JPA defaults to `EnumType.ORDINAL`. The database stores `0`, `1`, `2` — not `BASIC`, `PREMIUM`, `DELUXE`.

`src/main/resources/sql/sql-test-data` then inserts rows with `wash_package` values of `3` and `-1`. Neither is a valid ordinal for a three-constant enum. Reading those rows back will fail rather than return garbage.

If that's the intended lesson, it's a good one, and it's worth stating explicitly in a comment so the next reader doesn't take the file for working seed data. The takeaways:

- Ordinal mapping couples your stored data to *source code declaration order*. Insert `EXPRESS` between `BASIC` and `PREMIUM` and every existing row silently means something different.
- The database column carries no self-documenting value — `2` tells an operator running ad-hoc SQL nothing.
- Out-of-range values from any source outside the app blow up on read.

The fix is one annotation:

```java
@Enumerated(EnumType.STRING)
@NotNull(message = "Wash package is mandatory")
private WashPackage washPackage;
```

---

## Project layout

```
knowledgesharing/
└── src/main/java/com/aspect/knowledgesharing/
    ├── KnowledgeSharingApplication.java
    ├── config/database/logger/DatabaseInfoLogger.java   Startup connection/pool dump
    ├── controller/CarWashController.java                POST /api/carwashes
    ├── service/CarWashService.java
    ├── model/CarWash.java                               @Entity with declared indexes
    └── repository/CarWashRepository.java                JpaRepository<CarWash, Long>
```

Standard Controller → Service → Repository layering, with constructor injection via Lombok's `@RequiredArgsConstructor` rather than field `@Autowired`.

---

## Known issues

Worth fixing before this gets used as a reference implementation, since demo code tends to get copied verbatim.

**The JPA entity is the API contract.** `CarWash` is used directly as both `@RequestBody` and response body. Because `@Data` generates a setter for `id`, a client can POST a payload containing `"id": 5` — JPA will treat that as a detached entity and attempt a merge, overwriting record 5 instead of creating a new one. A `CarWashRequest` / `CarWashResponse` DTO pair closes this and decouples the wire format from the schema.

**`@Data` on an `@Entity`.** Lombok generates `equals()`/`hashCode()` across all fields including `id`. Since `id` is null before persist and populated after, an entity's hash code changes mid-lifetime — which breaks it inside any `HashSet` or as a `HashMap` key. `@Getter`/`@Setter` plus a hand-written `equals`/`hashCode` (or an `AbstractEntity` base class) is the safer pattern.

**`createAppointment` returns the wrong reference.** The service does `repository.save(carWash); return carWash;` rather than `return repository.save(carWash);`. It happens to work here because `IDENTITY` generation makes `save()` call `persist()`, which mutates the instance you passed in. The moment this method handles a detached entity, `save()` routes to `merge()`, which returns a *different* managed instance — and the returned object would silently be the stale one. Return the result of `save()`.

**Duplicate license plates produce a 500.** The unique index on `license_plate` is the only thing enforcing uniqueness, and nothing catches `DataIntegrityViolationException`. A repeat plate surfaces as an unhandled 500 instead of a `409 Conflict`. A `@RestControllerAdvice` handling that plus `MethodArgumentNotValidException` would make the API's error contract coherent.

**`server.tomcat.max-threads=200` is silently ignored.** That property was deprecated in Spring Boot 2.3 and removed in 2.4 — it does nothing on Boot 3.5. The current key is `server.tomcat.threads.max`. This is exactly the class of problem `DatabaseInfoLogger` exists to catch, so it's worth fixing on principle.

**Parameter-binding logs won't appear.** `logging.level.org.hibernate.type.descriptor.sql.BasicBinder=TRACE` targets the Hibernate 5 logger. Boot 3.5 ships Hibernate 6, where bound parameters log under `org.hibernate.orm.jdbc.bind`. Separately, `spring.jpa.properties.hibernate.type.descriptor.sql.BasicBinder=TRACE` sets a *logging level* as a *Hibernate property*, which has no effect at all — that line can go.

**`appointmentDate` is unvalidated.** It's nullable and carries no `@Future`, so an appointment can be booked in the past or omitted entirely. Given every other field is validated, this looks like an oversight rather than a decision.

**The root `.gitignore` starts with a UTF-8 BOM.** The first line is `\uFEFFtarget/`, so git reads the pattern as a literal BOM followed by `target/` and it never matches. The nested `knowledgesharing/.gitignore` has its own working `target/` rule, which masks the problem. Re-save the root file without a BOM.

**Unused imports throughout.** `KnowledgeSharingApplication` imports `DatabaseInfoLogger`, `ComponentScan`, `FilterType`, `ConfigurableApplicationContext`, and `LocalDateTime` — none are used. `CarWashRepository` imports `DatabaseInfoLogger`, `Logger`, and `LoggerFactory` for an interface with no body. `CarWashService` imports `@Autowired` while using constructor injection.

**`scanBasePackages` is redundant.** `@SpringBootApplication(scanBasePackages = "com.aspect.knowledgesharing")` names the class's own package, which is already the default scan root.

**`@Scope("prototype")` on a `CommandLineRunner` is misleading.** Spring Boot resolves `CommandLineRunner` beans once at startup, so prototype scope buys nothing here and suggests an intent that isn't realized. Remove it, or if per-invocation instances are genuinely wanted, that needs a different mechanism.

**`ddl-auto=update` on MySQL.** Fine for a teaching demo, but Hibernate's schema updater never drops or narrows columns and leaves no migration history. If this becomes a template others copy, Flyway belongs in it.

**`sql-test-data` has no file extension.** Renaming to `sql-test-data.sql` gets it syntax highlighting and makes its purpose obvious.

**Placeholder metadata in `pom.xml`.** The description reads "Demo project for knowledge sharing" (accurate, at least), but the empty `<licenses>`, `<developers>`, and `<scm>` blocks are Spring Initializr leftovers.

---

## License

None specified.
