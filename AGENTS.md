# AGENTS.md — Conference Schedule Optimizer

Instructions for coding agents working in this repository. `README.md` explains the project and the
conference-talk narrative; this file covers how to make changes safely. When the two disagree, the
code is the source of truth — please fix whichever document is stale.

## Project at a glance

A Spring Boot 4.2 / Java 25 application that assigns conference **talks** to **timeslots** with the
[Timefold](https://timefold.ai) solver and makes the result **explainable**:

- Scores and constraint matches are persisted per solution and per talk, and served over REST.
- A Spring AI explainer (`/v1/explanation`, prompt in `src/main/resources/prompts/`) turns them into
  natural-language explanations.
- An MCP server (`adapter/in/mcp`, endpoint `/mcp`) lets AI agents inspect the schedule, explain
  placements and run what-if scenarios (README §9).
- Solver progress is pushed to the frontend via Server-Sent Events (README §6.1).

Persistence is blocking Spring Data JPA on SQL Server with Flyway. Package root:
`org.example.conference`. The frontend lives in the sibling repo
`../conference-schedule-optimizer-frontend`.

## Architecture rules

The codebase is hexagonal. These boundaries keep the solver and AI layers swappable and keep the
core testable without Spring, so please preserve them:

- `application/` depends only on `domain/` and its own ports — never on `adapter/` or
  `infrastructure/`. Spring usage there is limited to `@Service`, `@Transactional` and `@Async`;
  keep it that way.
- Inbound adapters (`adapter/in/*`) call `application/port/in` interfaces, not use-case classes.
- Outbound adapters (`adapter/out/*`) implement `application/port/out` interfaces.
- Mapping between domain objects, JPA entities, API models and Timefold planning classes happens in
  adapters, using MapStruct. Domain objects are never JPA entities, HTTP DTOs or Timefold
  `@PlanningEntity` classes.
- Timefold-specific code (including its internal `impl` classes) stays inside
  `adapter/out/optimizer`.

## Layout

```
domain/                       Records / Lombok POJOs; no framework annotations
application/port/in|out       Inbound use-case ports, outbound ports
application/usecase           Use cases: planning, presets, pinning, scenarios, explain
application/workflow          PlanningSolutionWorkflow — async optimise + persist + publish event
adapter/in/restpreset         Preset CRUD REST
adapter/in/restplanning       Planning-solution REST
adapter/in/restexplain        AI explanation REST
adapter/in/sse                SSE endpoint + emitter registry (not in the OpenAPI spec)
adapter/in/mcp                Spring AI MCP server tools (reuses in-ports; no business logic)
adapter/out/optimizer         Timefold adapter + constraint catalogue; solver/ holds the
                              planning model, solver config and ConferenceConstraintProvider
adapter/out/explainer         Spring AI chat-model adapter + solution renderer
adapter/out/events            Spring ApplicationEvent publisher
adapter/out/preset|planning   JPA persistence (entity/, mapper/)
infrastructure/               Async, JPA auditing, AI and GraalVM native configuration
```

## Commands

```bash
git submodule update --init            # once after cloning: fetches the OpenAPI spec
mvn clean verify                       # full build + all tests (regenerates API + MapStruct code)
mvn -o test -Dtest=ClassName           # one test class (offline)
mvn -o test -Dtest=ClassName#method    # one test method
mvn spring-boot:run                    # app on :8080, Swagger UI at /swagger-ui/index.html
mvn -Pnative package                   # GraalVM native image (needs a GraalVM JDK 25)
```

Use JDK 25 (`export JAVA_HOME=$(/usr/libexec/java_home -v 25)` on macOS). JDK 27 fails inside
the Lombok annotation processor with `ExceptionInInitializerError: ...EndPosTable`. Running the app
needs a reachable SQL Server and an OpenAI key; configuration is described in README §8.

## Conventions

**Naming**

| Kind | Pattern | Example |
|---|---|---|
| Domain object | no suffix | `Talk`, `Timeslot`, `PlanningSolution` |
| User preset | `*Preset` | `TalkPreset` |
| JPA entity | `*Entity` | `TalkPresetEntity` |
| REST payload | `*ViewModel` / `*Request` | `TalkPresetViewModel` |
| Inbound adapter | `*RestInAdapter` | `PresetRestInAdapter` |
| Outbound adapter | `*OutAdapter` | `OptimizerOutAdapter` |
| Ports | `*InPort` / `*OutPort` | `PlanningUsecaseInPort`, `OptimizerOutPort` |
| MapStruct mapper | `*Mapper` | `PresetEntityMapper` |

**Code**

- Prefer records for new domain types; existing `@Data` POJOs are fine where already used.
- Make variables `final` unless reassigned; keep methods small and move non-trivial lambda bodies
  into named methods.
- Comment only what needs clarification.
- Keep changes scoped to the request. Don't add abstractions, configurability or refactors that
  weren't asked for; mention worthwhile follow-ups instead.

**Tests**

- Name the system under test `sut`; structure each test with `// given`, `// when`, `// then`.
- Unit tests use `@ExtendWith(MockitoExtension.class)` with `@Mock` / `@InjectMocks`, plus
  `@DisplayName`.
- Method names follow `methodName_shouldExpectedBehaviorWhenCondition`.
- Use fixed dates and times instead of `LocalDate.now()` / `LocalDateTime.now()` so tests are
  deterministic.
- Integration tests use the `*IT.java` suffix.

## Working in this repo

For anything beyond a small, local fix, outline a short plan and get approval before writing code.

### Change recipes

- **API endpoint or field.** The REST API is contract-first: the spec is the git submodule
  `src/main/resources/openapi` (repo `conference-schedule-optimizer-api`). Edit its `api.yaml`,
  rebuild so `openapi-generator` regenerates `org.example.conference.api.*`, then implement in the
  `*RestInAdapter` + mapper → use case → out-adapter. Mirror the change in the frontend: copy
  `api.yaml` there and run `npm run generate:api`. Generated sources live in `target/`; edit the
  spec, not the generated code.
- **Persisted field.** Update the domain record, the `*Entity`, the MapStruct mapper (drop any
  `@Mapping(ignore = true)` that should now map), and add a new Flyway migration
  `src/main/resources/db/migration/V1_0_<n>__<name>.sql`. Update `*ViewModel` / `*Request` and
  `api.yaml` if the field is exposed. Fix every positional constructor call of the record, including
  test fixtures such as `PresetEntityMapperTest` and `PresetRestInAdapterTest`, and assert the
  field maps through every layer. The `favorites` field is a good end-to-end reference.
- **Constraint.** Constraints live only in `ConferenceConstraintProvider` and use
  `HardMediumSoftScore`. Declare each with `.asConstraintDescribed("Stable human-readable name",
  description)`: the name and description feed the UI, the explain prompt and the MCP
  `listConstraints` tool via Timefold's constraint meta model, and the source file itself is shipped
  to the AI as context (README §4.1). Pick the score level by meaning (README §4.2) rather than
  inventing weights. Add a `ConstraintVerifier` test and update the expected list in
  `TimefoldConstraintCatalogOutAdapterTest`.
- **New classpath resource read at runtime** (prompt, template, etc.). Register it in
  `NativeConfiguration` runtime hints and in
  `src/main/resources/META-INF/native-image/.../reachability-metadata.json`; otherwise it silently
  goes missing in the native image.

### Definition of done

1. The smallest relevant test passes; run `mvn clean verify` when you touched the build, the API
   spec, mappers or more than one layer.
2. No generated code (`target/`, `org.example.conference.api.*`, MapStruct impls) is committed.
3. `README.md` and this file still describe reality for anything you changed.

## Gotchas

- **SQL Server dialect.** Migrations use `GO` separators, `DATETIMEOFFSET`, `BIT` and sequence
  defaults; H2/Postgres syntax won't run.
- **Blocking, not reactive.** This is Spring MVC + JPA; don't introduce `Mono`/`Flux`.
- **No Timefold Spring Boot starter.** It isn't Spring Boot 4 compatible yet, so only
  `timefold-solver-core` is used and the `SolverFactory` is wired manually
  (`ConferenceSolverConfig`).
- **Constraint source resource.** The Maven build copies `ConferenceConstraintProvider.java` to
  `classpath:constraints/`. IntelliJ's own builder doesn't, and it shares `target/classes` with
  Maven; if `TimefoldConstraintCatalogOutAdapterTest.getConstraintSource_*` fails with an empty
  string, rebuild with `mvn clean verify` or delegate IDE builds to Maven.
- **`.env` is a properties file**, imported via `spring.config.import`. Only keys referenced by an
  exact `${...}` placeholder in `application.yml` take effect (README §8). Never commit it.
