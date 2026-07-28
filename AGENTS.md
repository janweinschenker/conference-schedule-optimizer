# AGENTS.md — Conference Schedule Optimizer

Guidance for AI agents working in this repository. For project background and the talk narrative,
see `README.md`; this file is the **operational contract** for making changes.

## What this is

A Spring Boot 4 / Java 25 app that assigns conference **talks** to **timeslots** with a
[Timefold](https://timefold.ai) constraint solver, and exposes **explainable** results (scores +
constraint matches) over REST. Blocking JPA on **SQL Server**. Hexagonal architecture. Package root
`org.example.conference`.

> Planned but not yet built: an **MCP server + Spring AI** layer for explanation, weight-tuning and
> scenario planning. Keep new code friendly to that direction.

## Golden rules

1. **Hexagonal boundaries are mandatory.**
   - `application/` must **never** import from `adapter/`.
   - `adapter/in/*` depends only on `port/in` interfaces (never on use-case impls).
   - `adapter/out/*` implements `port/out` interfaces.
   - **All mapping happens in adapters** (MapStruct). The application core stays framework-free.
   - Domain objects are **never** used as JPA entities or HTTP DTOs.
2. **The REST API is contract-first and the spec is a git submodule.**
   `src/main/resources/openapi` → repo `conference-schedule-optimizer-api`. To change the API, edit
   `api.yaml` in the submodule, then rebuild so `openapi-generator` regenerates
   `org.example.conference.api.*`. Never hand-edit generated sources. Run
   `git submodule update --init` after cloning.
3. **Do not commit generated code.** API models/interfaces and MapStruct impls are build outputs
   under `target/`.
4. **Always make a plan before implementing and get approval before writing code** (see the user's
   global workflow). Prefer the architect → test-writer → developer → reviewer pipeline for
   features, new integrations, architectural changes, or changes spanning 3+ source files.

## Layout

```
domain/                     Plain Java (records or Lombok POJOs); no framework/persistence/HTTP annotations
application/port/in|out     Use-case + outbound port interfaces
application/usecase         Use-case impls (no framework imports)
application/workflow        PlanningSolutionWorkflow — orchestrates optimize + persist (@Async)
adapter/in/restpreset       Preset CRUD REST (+ mapper/)
adapter/in/restplanning     Planning-solution REST (+ mapper/)
adapter/out/optimizer       Timefold adapter; solver/ holds the @PlanningEntity/@PlanningSolution + constraints
adapter/out/preset          JPA persistence for presets (entity/, mapper/)
adapter/out/planning        JPA persistence for planning solutions (entity/, mapper/)
infrastructure/             JpaConfig, BaseEntity (auditing), common mapper config
```

## Naming conventions

| Kind | Convention | Example |
|---|---|---|
| Domain object | no suffix | `Talk`, `Timeslot`, `PlanningSolution` |
| User preset | `*Preset` | `TalkPreset`, `TimeslotPreset` |
| JPA entity | `*Entity` | `TalkPresetEntity` |
| REST payload | `*ViewModel` / `*Request` | `TalkPresetViewModel`, `TalkPresetRequest` |
| Inbound adapter | `*RestInAdapter` | `PresetRestInAdapter` |
| Outbound adapter | `*OutAdapter` | `OptimizerOutAdapter` |
| Inbound port | `*InPort` | `PlanningUsecaseInPort` |
| Outbound port | `*OutPort` | `OptimizerOutPort` |
| MapStruct mapper | `*Mapper` | `PresetEntityMapper` |

## Build, run, test

```bash
git submodule update --init      # required: fetch the OpenAPI spec
mvn clean verify                 # build + all tests (regenerates API + MapStruct sources)
mvn spring-boot:run              # run on :8080; Swagger UI at /swagger-ui/index.html
mvn -o test -Dtest=ClassName             # single test class (offline)
mvn -o test -Dtest=ClassName#method      # single test method
```

- Requires **Java 25**. A reachable **SQL Server** is needed to run the app (config via
  `application.yml` / `.env`); Flyway migrates on startup.
- Run the **smallest** test that covers your change; escalate to `mvn clean verify` only when needed.

## Coding style

- Prefer **records** for domain types; existing Lombok POJOs (`@Data`) are acceptable where already
  used. No JPA/Jackson/HTTP annotations in `domain/`.
- Variables `final` unless reassigned. Keep methods small; extract non-trivial logic out of lambdas.
- Timefold constraints live only in `ConferenceConstraintProvider`; use `HardSoftScore`. Give every
  constraint a clear `.asConstraint("Human readable name")` — these names surface in the UI and in
  the (future) AI explanations, so keep them descriptive and stable.
- Comment only what needs clarification.

## Testing conventions

- System under test is named `sut`; structure `// given` / `// when` / `// then`.
- `@ExtendWith(MockitoExtension.class)` with `@Mock` / `@InjectMocks`; `@DisplayName` for readability.
- Test naming: `methodName_shouldExpectedBehaviorWhenCondition`.
- **No** `LocalDate.now()` / `LocalDateTime.now()` in tests — use fixed values.
- Integration tests use the `*IT.java` suffix.
- When you add a field to a domain record, update its **positional constructor** call sites,
  including test fixtures (e.g. `PresetEntityMapperTest`, `PresetRestInAdapterTest`), and assert the
  new field maps through every layer.

## Common change recipes

- **Add/rename an API endpoint or field:** edit the submodule `api.yaml` → rebuild → implement in the
  matching `*RestInAdapter` + mapper → use-case → out-adapter. Mirror the change in the frontend
  (`../conference-schedule-optimizer-frontend`): copy `api.yaml` and run `npm run generate:api`.
- **Add a persisted field:** update domain record, `*Entity`, the relevant MapStruct mapper (remove
  any `@Mapping(ignore=true)` if it should now map), a **new Flyway migration**
  (`V1_0_x__*.sql`, SQL Server dialect with `GO` separators), and the `*ViewModel`/`*Request` +
  `api.yaml` if it is exposed. (Reference: how `favorites` was threaded end-to-end.)
- **Add/adjust a constraint:** edit `ConferenceConstraintProvider`; add a solver test asserting the
  score/feasibility effect.

## Gotchas

- Migrations are **SQL Server–specific** (`GO`, `DATETIMEOFFSET`, `BIT`, sequence defaults). Don't
  write H2/Postgres syntax.
- Weights are currently **fixed** (`ONE_HARD` / `ONE_SOFT`). Making them configurable is a planned
  feature — don't assume tunable weights exist yet.
- This project is **blocking JPA**, not reactive — no `Mono`/`Flux`, no `.block()` concerns here.
- The Timefold **Spring Boot starter** is not yet Spring Boot 4 compatible; only
  `timefold-solver-core` is used, so the `SolverFactory`/`Solver` are wired manually in the optimizer
  adapter rather than auto-configured.
```
