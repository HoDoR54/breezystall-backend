---
name: verify-build
description: Standard verification workflow for this repo — compile checks, MapStruct failure diagnosis, Flyway/Hibernate startup validation, and separating pre-existing failures from ones you introduced. Use before claiming any task complete.
---

# Verify build

There is no CI. Compilation, unit tests, and (for risky paths) Testcontainers integration tests are the safety net. Match verification depth to the change. Testing conventions live in the `write-tests` skill — read it before writing or running tests.

## 1. Always: compile

```
./mvnw compile
```

Fast, catches MapStruct and Lombok issues.

## 2. Diagnosing MapStruct failures

- `unmappedTargetPolicy = ReportingPolicy.ERROR` (set in `MapperConfiguration`, `common/infrastructure/config/`) means any unmapped target field fails compilation with `unmapped target property` errors listing the field names. Fix by mapping them or `@Mapping(target = "...", ignore = true)`.
- Lombok/MapStruct interaction: processor order in `pom.xml` (Lombok → `lombok-mapstruct-binding` → MapStruct) makes Lombok-generated getters visible to MapStruct. If a builder/getter seems missing, suspect stale build: `./mvnw clean compile`.
- When behavior is unclear, read the generated impl: `target/generated-sources/annotations/com/breezystall/.../<Name>MapperImpl.java`.

## 3. Startup validation (when schema or datasource code changed)

Run if you touched migrations, entities, or datasource/tenant routing code — requires `.env` and a reachable Postgres:
```
make run
```
Two sequential checks at startup:
1. Flyway applies new migrations — failure shows as `FlywayException` (e.g. checksum mismatch = an applied migration was edited; never do this).
2. Hibernate `SchemaValidator` runs (`ddl-auto: validate`) — `Schema-validation: missing table [x]` / `missing column [y]` means entity and migration are out of sync; the message names the exact mismatch.

Bootstrap tasks (RBAC, super admin) also run at startup — a failure there is usually data/bootstrap logic, not schema. Ctrl-C after successful startup; `make db-seed` adds nothing for verification purposes.

## 4. Tests

```
make test          # ./mvnw test — unit tests + ITs (surefire/failsafe per write-tests skill)
./mvnw test -Dtest=ClassName        # focused unit test
./mvnw verify -Dit.test=ClassName   # focused integration test (adjust to the IT runner convention once set)
```

ITs need Docker (Testcontainers). If Docker is down, run unit tests only and say so — do not claim IT coverage you didn't run. New endpoint/service/migration/security changes require the tests listed in the `write-tests` skill's "What requires tests" table.

## 5. Pre-existing vs introduced failures

1. Before changing code (or via `git stash`), run `./mvnw compile` and note failures — the `target/` dir may hold stale state; when in doubt compare against a clean `git status`/`git diff`.
2. After changes, re-run. Only failures that appear/change are yours.
3. Startup failures: check whether the previous startup on this DB already succeeded. Flyway checksum errors, for example, indicate an applied migration was modified (possibly by an earlier session), not by current code.

## Scope guide

- Java-only change not touching mappers: step 1 (+ unit tests if logic changed).
- Mapper/DTO changes: steps 1–2.
- Migration/entity/datasource changes: steps 1–3 plus an IT boot check.
- Endpoint/service/security changes: steps 1, 4 — tests are part of the change, not optional.
- Never run `make run` for a docs-only or config-comment change.
