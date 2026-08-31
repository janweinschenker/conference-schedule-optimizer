# Conference Schedule Optimizer

An **explainable conference timetabling** application built as a demo for a **conference talk
proposal** (JavaLand 2027). It combines a [Timefold](https://timefold.ai) constraint solver with a
(planned) **Spring AI / MCP** layer so that a GenAI agent can *explain* planning decisions and drive
*what-if scenario planning*.

This document captures the full context of the project so work can be resumed in a new session.

---

## 1. The conference talk

**Audience:** a Java developer conference (engineers & architects — *not* optimization experts).

**Core message:** show how little effort it takes to (a) use Timefold as a constraint solver for a
real planning problem, and (b) use Spring AI to make the resulting solution **explainable** and
**interactively explorable**. The AI turns an opaque optimization result into something a human can
interrogate ("why is talk A in room 4 at 15:00?") and experiment with ("if I move talk B to room 7,
does the schedule get better?").

**Conference motto:** JavaLand 2027 runs under the German proverb *"Weiter gedacht"* ("taking it a
step further") — the talk's framing leans on that idea (a solver result is not the end; the AI layer
takes it further into explanation and scenario exploration). Note: the submitted **title** must not
contain the phrase "Weiter gedacht" itself.

**Stated learning objectives (Lernziele):**

1. Planungsoptimierung mit Constraint-Solvern (planning optimization with constraint solvers).
2. Grundkonzepte eines MCP-Servers (core concepts of an MCP server).
3. Spring AI in der Praxis einsetzen (using Spring AI in practice).

**Prerequisites to assume:** solid Java + Spring Boot; no prior optimization/OR knowledge.

**Keywords:** Timefold · Constraint Solving · Spring AI · MCP · Explainable Planning.

**Demo questions the AI agent should answer (the "explainability" payoff):**

- "Why was talk A planned in room 4 at 15:00?"
- "Why was talk A *not* placed in another timeslot?"
- "If we move talk B to room 7, would that produce a better result?" (scenario planning)
- A fourth demo scenario intentionally frames the "take it a step further" idea — starting from a
  feasible schedule and letting the agent push it further into a better/what-if solution.

---

## 2. Project idea

Plan a conference timetable: assign **talks** to **timeslots** (a timeslot = a room at a time, with
a seat count and A/V equipment). The optimizer respects hard requirements and optimizes soft
preferences. Every planning result carries its **score** and the **constraint matches** that explain
it, both at the solution level and per talk — this is what makes the result *explainable* and what
the future AI layer will narrate and manipulate.

Three pillars:

1. **Timefold solver** — finds a good talk→timeslot assignment under constraints.
2. **Explainable solutions** — scores + constraint matches are persisted on domain objects and
   exposed via REST, so any placement can be justified.
3. **MCP server + Spring AI** *(planned)* — a GenAI agent uses tools to (a) change constraint
   weights/variables, (b) explain placements, and (c) run scenario ("what-if") planning.

---

## 3. Architecture

Spring Boot **4** / Java **25**, **hexagonal architecture**, package root
`org.example.conference`. Persistence is **blocking JPA on SQL Server** (this project is *not*
reactive). MapStruct maps between layers; mapping happens **only in adapters**.

```
domain/                         Pure domain records (no framework annotations)
  Talk, Timeslot, TalkPreset, TimeslotPreset,
  PlanningSolution, Score, ConstraintMatch
application/
  port/in/                      Use-case interfaces (…InPort)
  port/out/                     Outbound ports (OptimizerOutPort, PresetPersistenceOutPort, …)
  usecase/                      Use-case implementations (no framework imports)
  workflow/                     PlanningSolutionWorkflow (orchestrates optimize + persist, @Async)
adapter/
  in/restpreset/                REST CRUD for presets  (+ mapper/)
  in/restplanning/              REST for planning solutions (+ mapper/)
  out/optimizer/                Timefold solver adapter
    solver/                     ConferenceConstraintProvider, ConferenceSolution,
                                TalkAssignment (@PlanningEntity), SolverTimeslot
    mapper/                     PresetMapper (TalkPreset→Talk, TimeslotPreset→Timeslot)
  out/planning/                 JPA persistence for planning solutions (entity/, mapper/)
  out/preset/                   JPA persistence for presets (entity/, mapper/)
infrastructure/                 JpaConfig, common mapper config, BaseEntity (auditing)
```

**Hard rules:** `application/` never imports `adapter/`; inbound adapters depend only on `port/in`;
outbound adapters implement `port/out`; domain records are never used as JPA entities or HTTP DTOs.

### The OpenAPI spec is a git submodule

`src/main/resources/openapi` is a **git submodule**
(`conference-schedule-optimizer-api`). The REST API is **contract-first**: the
`openapi-generator-maven-plugin` (v7.14.0) generates the Spring interfaces + models
(`org.example.conference.api.*`) at build time. Change the API by editing `api.yaml` in the
submodule, then rebuild. Run `git submodule update --init` after cloning.

---

## 4. Domain & solver details

**Solver mapping:** before a run, `TalkPreset`/`TimeslotPreset` (user-maintained) are turned into
`Talk`/`Timeslot` planning facts. In the solver model, `TalkAssignment` is the `@PlanningEntity`
whose planning variable is the assigned `SolverTimeslot`; `ConferenceSolution` is the
`@PlanningSolution` holding a `HardMediumSoftScore`. The planning variable
[allows unassigned values](#42-score-levels-instead-of-magic-weights), so an over-booked conference
leaves surplus talks without a timeslot instead of becoming unsolvable.

**Constraints** (`ConferenceConstraintProvider`, `HardMediumSoftScore`):

| Constraint                           | Type   | Rule                                                      |
|--------------------------------------|--------|-----------------------------------------------------------|
| Beamer required but not available    | hard   | talk needs a beamer the room lacks                        |
| Flipchart required but not available | hard   | talk needs a flipchart the room lacks                     |
| Room capacity exceeded               | hard   | `favorites > seats` (penalized by the overflow)           |
| Two talks in the same timeslot       | hard   | no timeslot double-booking                                |
| Speaker double-booked                | hard   | one speaker, two timeslots that overlap in time           |
| Time preset honored                  | hard   | a requested start time and/or room must be met            |
| Talk left unscheduled                | medium | penalize a talk with no timeslot by its `favorites`       |
| Minimize wasted seats                | soft   | penalize `seats − favorites` (prefer close-fitting rooms) |

Every constraint is declared with Timefold's `asConstraintDescribed(name, description, group)`, so
its human-readable rationale lives **next to the code that implements it**. See
[§ 4.1](#41-self-describing-constraints-single-source-of-truth).

**Presets** (`timePreset`, `roomPreset`) are *requests*, not locks, and are enforced independently:
a talk may ask for a start time, a room, or both. When both resolve to exactly one timeslot the talk
is additionally **pinned** to it, which reserves the slot even in an over-booked conference.

A requested room that matches no room in the conference is a typo, not a constraint: it is resolved
to `null` in `ConferenceSolutionMapper` and silently ignored. That check deliberately lives in the
*mapper* rather than in the constraint. Expressing it in the constraint would need Timefold's
`ifExists`, which filters the whole stream — so a misspelled room would also forgive a genuine
**time** violation on the same talk, because both rules share one constraint. A guard test pins this
design decision down.

**`favorites`** models expected attendance and is compared against room **seats** (capacity).
It flows preset → planned `Talk` → solver, and is surfaced in the UI.

> **Not yet implemented (planned for the talk):** *variable / weighted* constraints. Weights are
> currently fixed (`ONE_HARD` / `ONE_MEDIUM` / `ONE_SOFT`) and the ranking between competing goals is
> expressed by the score *level* rather than by a magic multiplier (see
> [§ 4.2](#42-score-levels-instead-of-magic-weights)). Making weights configurable — and letting the
> AI agent tune them — is a key part of the intended demo.

### 4.1 Self-describing constraints (single source of truth)

Anything an LLM is told about the constraints is **derived from the solver**, never hand-written
twice. Two complementary levels of context, both produced by the code that actually runs:

| Level | Source | Used for |
|-------|--------|----------|
| Constraint catalogue | Timefold's **constraint meta model** — name, group, weight and the description passed to `asConstraintDescribed(...)` | the `{constraints}` block of the explain prompt, the `listConstraints` MCP tool |
| Constraint implementation | the **Java source file**, shipped as a classpath resource by the Maven build (`src/main/java/.../ConferenceConstraintProvider.java` → `classpath:constraints/`) | the `{constraintSource}` block of the explain prompt, the `getConstraintSource` MCP tool |

`TimefoldConstraintCatalogOutAdapter` implements `ConstraintCatalogOutPort` and exposes both. Adding,
removing or re-describing a constraint therefore updates the explain prompt **and** the MCP tools at
once — the catalogue can never claim a rule the solver does not enforce.

Reaching the meta model needs Timefold implementation classes (`DefaultSolverFactory` →
`AbstractConstraintStreamScoreDirectorFactory#getConstraintMetaModel`), as version 1.16 exposes no
public accessor. That is confined to the one out-adapter where Timefold is already a permitted
dependency; the rest of the application only sees the `ConstraintDescriptor` domain record.

The source-code level matters because a description explains *intent*, while the code is the ground
truth for *mechanics* — e.g. that "Room capacity exceeded" penalizes `favorites − seats` linearly, or
that the speaker-overlap check is a half-open interval test. Handing the model the real code lets it
answer precise "how much / why exactly" questions without anyone maintaining a parallel prose copy.

**Explainability data:** after solving, each `Talk` and the `PlanningSolution` carry a `Score`
(`hardScore`, `mediumScore`, `softScore`, `feasible`) and a `List<ConstraintMatch>`
(`constraintName`, `hardScore`, `mediumScore`, `softScore`). These are **persisted** and exposed via
REST.

### 4.2 Score levels instead of magic weights

Two goals collided: *schedule every talk* and *pack rooms efficiently*. With both on the soft level
they compete numerically, so the solver would drop a perfectly schedulable talk whenever its
`favorites` happened to be smaller than the wasted seats it caused. The usual quick fix — multiply
one penalty by a big constant — is exactly the anti-pattern Timefold warns about: the constant is
a guess, it silently breaks when the input scales, and nobody can explain it on stage.

The relationship is not numeric, it is **lexicographic**: no amount of tidy room packing justifies
cancelling a talk. Timefold expresses that directly with a third score level, so the constraint
weights stay at a plain `ONE_HARD` / `ONE_MEDIUM` / `ONE_SOFT`:

| Level  | Question it answers                | Beaten by |
|--------|------------------------------------|-----------|
| hard   | Is this schedule even legal?       | nothing   |
| medium | How much of the conference fits?   | hard      |
| soft   | How well do the rooms fit?         | hard, medium |

A run with 8 talks and 7 bookable timeslots now scores `0hard/-105medium/-369soft` and stays
**feasible**: the single dropped talk is the one with the fewest `favorites` (105), because
`talkNotScheduled` penalizes by `favorites`. Overflow is a ranked, explainable outcome rather than an
error.

This shape flows all the way through: `ScenarioResult.improved()` compares baseline and scenario
level by level (not Pareto-style), so a what-if move that fixes a hard conflict at a soft cost is
correctly reported as an improvement — the same ordering the solver itself uses.

---

## 5. Persistence

- **SQL Server** (JDBC `mssql-jdbc`), managed by **Flyway** (SQL Server dialect, `GO` batch
  separators). Migrations live in `src/main/resources/db/migration/`:
    - `V1_0_0__create_schema.sql`
    - `V1_0_1__add_scoring.sql`
    - `V1_0_2__create_presets.sql`
    - `V1_0_3__planning_solution_fk.sql`
    - `V1_0_4__talk_preset_favorites.sql` (adds `favorites INT NOT NULL DEFAULT 0`)
    - `V1_0_5__talk_preset_pinning.sql`
    - `V1_0_6__drop_talk_timeslot_unique.sql` (replaces `UQ_talk_timeslot_id` with a plain index, so
      an infeasible schedule can be stored and shown as infeasible rather than crashing the save)
    - `V1_0_7__add_medium_score.sql` (adds `medium_score` to `planning_solution`, `talk` and
      `constraint_match`; nullable, like its hard/soft siblings, since unsolved rows have no score)
- Scores map directly onto entity columns (`hardScore`, `mediumScore`, `softScore`, `feasible`) on
  both the talk and planning-solution entities. `ConstraintMatch` is its own entity, `@ManyToOne` to
  both `PlanningSolution` and `Talk`.
- Schema `conference`; sequences with `allocationSize = 50`; `BaseEntity` provides JPA auditing
  (`created`, `updated`, `createdBy`, `updatedBy`).

---

## 6. REST API

Base path `/v1`. Two tags: **preset** and **planningsolution**.

**Presets (full CRUD, canonical REST status codes):**

- `GET /v1/preset/timeslot` · `POST /v1/preset/timeslot` (→ 201)
- `GET|PUT|DELETE /v1/preset/timeslot/{id}`
- `GET /v1/preset/talk` · `POST /v1/preset/talk` (→ 201)
- `GET|PUT|DELETE /v1/preset/talk/{id}`

**Planning solution:**

- `POST /v1/planningsolution` → **202 Accepted**, no body. Triggers an **asynchronous** solve+persist
  (`PlanningSolutionWorkflow.createPlanningSolution()` is `@Async`) and returns immediately.
- `GET /v1/planningsolution/latest` → newest solution incl. all talks, timeslots, scores and
  constraint matches; **404** if none exists yet.
- `GET /v1/planningsolution/events` → **Server-Sent Events** stream (see §6.1). Hand-written
  controller, deliberately kept out of the OpenAPI spec (the generator has no SSE concept).

### 6.1 Live updates via Server-Sent Events

Solving is asynchronous, so `POST /v1/planningsolution` returns **202** long before a schedule
exists. Rather than have the UI poll, the backend pushes a `solution-changed` event the moment a new
solution is persisted, and the frontend refetches.

The chain is deliberately simple and fully in-process:

```
PlanningSolutionWorkflow  --save()-->  PersistenceOutAdapter   (@Transactional — commits here)
         |
         +-- solutionEventOutPort.solutionSaved(saved)   <-- published AFTER commit
                       |
         SpringEventPublisherOutAdapter --> ApplicationEventPublisher
                       |
         SolutionEventsRestInAdapter (@EventListener) --> SseEmitterRegistry.broadcast(...)
                       |
                  browser EventSource
```

Details worth knowing:

- The event is published **after `save()` returns**. `@Transactional` sits on
  `PersistenceOutAdapter.save()` and the workflow itself is *not* transactional, so the commit has
  already happened. A `@TransactionalEventListener` would therefore never fire — there is no active
  transaction at publish time. A plain `@EventListener` is the correct choice.
- The workflow publishes the **saved** instance, not the optimizer's return value: only the saved one
  carries a database id.
- Emitters have a **5-minute** timeout, so clients must reconnect (`EventSource` does this natively).
  A comment-only `:ping` heartbeat every 20 s keeps proxies from closing idle connections.

**Why not let the database trigger the event?** That was the original idea, and it was investigated
against the real container rather than the docs. Azure SQL Edge has no CDC and no Change Tracking,
and Service Broker — the one working notification mechanism — **cannot be enabled on `master`**,
which is the database this app uses. PostgreSQL would make this genuinely easy (one `pg_notify`
trigger function, broadcast to all listeners); MariaDB cannot do it at all. Since this is a
conference showcase, publishing in code after `save()` is the honest, simple choice.

`SolutionEventOutPort` is the seam that keeps that door open: swapping the in-process publisher for a
`LISTEN/NOTIFY` or Service Broker adapter would not touch a single line of the application core —
*weiter gedacht*.

---

## 7. Frontend

Lives in a **separate repository**: `conference-schedule-optimizer-frontend`
(sibling dir `../conference-schedule-optimizer-frontend`).

- **Angular 21**, standalone components + **signals** (zoneless — uses
  `provideZonelessChangeDetection()`), **Angular Material**.
- **Typed API client generated** from this backend's `api.yaml` (openapi-generator
  `typescript-angular`); dev proxy forwards `/v1` → `http://localhost:8080` (no CORS setup needed).
- **Presets view** (`/presets`): table-based CRUD with **inline row editing** for talk & timeslot
  presets, plus **per-column sorting, per-column filtering, and a reset** (all signal-driven).
- **Schedule view** (`/schedule`): styled room × time timetable; **score banner** (feasible +
  hard/soft); click a talk to see **why it was placed there** (its constraint matches); overall
  constraint breakdown; empty/404 and error states.
- **"Optimize now"** button (top-left of the app toolbar) calls `POST /v1/planningsolution`.
- **Live updates**: `SolutionEventsService` subscribes to `/v1/planningsolution/events` (§6.1) via a
  native `EventSource` and the schedule **silently re-fetches** when the solver finishes — click
  "Optimize now", and ~30 s later the new timetable simply appears. The refresh deliberately never
  raises the loading spinner and keeps the current schedule if a refresh fails, so nothing flashes or
  blanks on a projector mid-talk.

When the backend `api.yaml` changes, re-copy it into the frontend's `openapi/api.yaml` and run
`npm run generate:api`.

---

## 8. Build & run

```bash
git submodule update --init          # fetch the OpenAPI spec submodule
git submodule update --init --force  # fetch the OpenAPI spec submodule with force
mvn clean verify                     # build + tests (regenerates API + MapStruct sources)
mvn spring-boot:run                  # start on :8080  (Swagger UI at /swagger-ui/index.html)
```

Requires Java 25. A local **SQL Server** must be reachable. Flyway applies migrations on startup.

**Configuration (`.env`).** `application.yml` declares
`spring.config.import: optional:file:.env[.properties]`, so `.env` is read as a **properties file**,
not as shell environment variables. Only keys that `application.yml` references by exact name with a
`${...}` placeholder have any effect — relaxed binding (`SPRING_DATASOURCE_URL` →
`spring.datasource.url`) applies to real environment variables only, so such keys are silently
ignored. The live keys are:

| Key | Feeds |
|-----|-------|
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | `spring.datasource.*` (Hibernate/JPA) |
| `FLYWAY_URL`, `FLYWAY_USER`, `FLYWAY_PASSWORD` | `spring.flyway.*` |
| `OPENAI_API_KEY`, `OPENAI_ORG_ID`, `OPENAI_PROJECT_ID` | Spring AI |
| `SPRING_AI_OPENAI_CHAT_OPTIONS_MODEL` | the chat model (other chat options are literal in `application.yml`) |
| `MCP_SERVER_ENABLED` | whether `/mcp` is exposed |

`DB_URL` and `FLYWAY_URL` must address the **same** database. `DB_URL` defaults to
`...databaseName=master`, so omitting it lets Flyway migrate the real database while every JPA query
fails against `master` with `Invalid object name 'conference.planning_solution'`. Use
`encrypt=true;trustServerCertificate=true` for the container's self-signed certificate.

Useful test commands:

```bash
mvn test -Dtest=ClassName            # single class
mvn test -Dtest=ClassName#method     # single method
```

Testing conventions: system under test named `sut`; `// given / // when / // then`;
`@ExtendWith(MockitoExtension.class)`; `@DisplayName`; no `LocalDate.now()`/`LocalDateTime.now()` in
tests; `*IT.java` for integration tests.

---

## 9. MCP server (agent-driven demo)

The planner is also exposed over the **Model Context Protocol** so an external GenAI agent (e.g.
**GitHub Copilot CLI**) can inspect the schedule, explain placements and try scenarios by calling
tools — the agent owns the reasoning loop, the app just answers.

Built with **Spring AI MCP** (`spring-ai-starter-mcp-server-webmvc`, Streamable-HTTP transport). The
adapter lives in `adapter/in/mcp/` and reuses the existing application in-ports — no business logic
is duplicated. Config is under `spring.ai.mcp.server` in `application.yml`; disable with
`MCP_SERVER_ENABLED=false`.

**Endpoint:** `POST http://localhost:8080/mcp` (single Streamable-HTTP endpoint).

**Tools**

| Tool | Purpose |
|------|---------|
| `getLatestSolution` | The newest schedule: score, timeslots (rooms + times), talk assignments — each talk carries its `talkId` and `timeslotId`. |
| `getSolution(id)` | A specific schedule by id, same payload as above. |
| `listConstraints` | The HARD + SOFT rules the solver optimizes for, derived at runtime from the solver itself. |
| `getConstraintSource` | The **Java source** of the constraint implementation — ground truth for how penalties are computed. |
| `explainTalkPlacement(talkId)` | Natural-language reason for a talk's placement (routes through the Spring AI explain feature). |
| `whatIfMove(talkId, timeslotId)` | Pins the talk to that timeslot, **re-solves**, and reports the baseline-vs-scenario score delta — without changing the saved plan. |
| `pinTalkToTimeslot(talkId, timeslotId)` | **Changes the saved plan**: moves the talk to that timeslot for good and re-scores it. Where `whatIfMove` only simulates, this commits. |
| `unpinTalk(talkId)` | Releases a talk again: clears its timeslot and its time/room request, and re-scores. |
| `startPlanning` | Re-plans the current schedule — pinned talks stay put, everything else is re-optimized — and saves the result as a new schedule. |

Together these turn the read-only tool set into a loop the agent can actually drive: *look at the plan →
ask why → try a move → commit or release it → re-plan*.

Three details are worth knowing, because they are the ones an agent gets wrong:

- **A pin is stored as a time + room request, not as a link to a row.** That is what makes it survive a
  re-planning run (see [§4](#4-domain--solver-details)). It also means `unpinTalk` cannot tell an agent's pin from a
  room the speaker originally asked for — it clears both.
- **Pinning re-scores immediately, and the plan may turn infeasible.** Pinning a talk with 201 favourites
  into a 200-seat room reports `-1 hard, feasible = false` right away, in the tool response, in
  `getLatestSolution` and on the SSE feed. The plan never claims to be healthier than it is.
- **`startPlanning` saves a *new* schedule, so every `talkId` and `timeslotId` changes.** Ids must be
  re-read afterwards; pinning with stale ids fails with an error that says exactly that.

**Register it with Copilot CLI** (`~/.copilot/mcp-config.json`):

```json
{
  "mcpServers": {
    "conference-optimizer": {
      "type": "http",
      "url": "http://localhost:8080/mcp",
      "headers": { "Authorization": "local-demo" },
      "tools": ["*"]
    }
  }
}
```

The server has no security, so the `Authorization` value is arbitrary — it only stops Copilot from
starting an OAuth handshake for the remote server. Restart the CLI, then run `/mcp` to see the tools.
(Copilot may still label the server `OAuth: needs authentication`; that's a cosmetic status — tool
calls work regardless.)

Quick sanity check without the agent:

```bash
curl -sS -X POST http://localhost:8080/mcp \
  -H 'Content-Type: application/json' -H 'Accept: application/json, text/event-stream' \
  -d '{"jsonrpc":"2.0","id":1,"method":"tools/list"}'
```

**Example prompts**

- *"What does the current conference schedule look like? List each talk with its room and time."*
- *"List the conference constraints and explain what each one does."*
- *"Why is talk 3 placed in its current timeslot?"*
- *"What if I move talk 3 to timeslot 2 — would the schedule get better or worse?"*
- *"Try moving each of the three most-favorited talks to a bigger room and tell me which move helps most."*

---

## 10. Status & next steps

**Done**

- Timefold solver with 6 constraints (hexagonal out-adapter) and preset→planning-fact mapping.
- Scores + constraint matches on domain objects, persisted (JPA/SQL Server) and exposed via REST.
- Full preset CRUD hexagonal stack, contract-first via the OpenAPI submodule.
- Async "start planning" endpoint + workflow; "get latest solution" endpoint.
- `favorites` added end-to-end (spec → request/view models → domain → entity → migration → solver →
  frontend form).
- **Preset pinning**: a talk can be pinned to a start time (and optionally a room); the solver locks
  it there when a matching timeslot exists, threaded through all hexagonal layers + the frontend form.
- **Spring AI explainability**: natural-language "why this placement" grounded in the schedule and
  constraints.
- **Scenario / what-if planning**: `whatIfMove` pins a talk and re-solves to compare scores.
- **Agent-driven replanning**: `pinTalkToTimeslot` / `unpinTalk` / `startPlanning` let the agent commit a
  change, release it again and re-plan around the pins — every write re-scores the plan, so it can never
  report a feasibility it does not have.
- **MCP server** (Spring AI) exposing the tools above to an external agent.
- **Self-describing constraints**: the AI context (explain prompt + MCP tools) is derived from the
  solver's constraint meta model and the constraint source code — no hand-maintained prose.
- Angular frontend: presets CRUD (sort/filter/reset) + explainable schedule view + "Optimize now".

**Planned**

- **Variable / weighted constraints** the agent can tune (replace the fixed
  `ONE_HARD`/`ONE_MEDIUM`/`ONE_SOFT` weights), plus
  an MCP tool to adjust the weights and re-solve.

---

## 11. Key files

- `pom.xml` — Timefold 1.16, Spring Boot 4, Java 25, MapStruct, Flyway (SQL Server), openapi-generator.
- `src/main/resources/openapi/api.yaml` — **API contract (git submodule)**.
- `adapter/out/optimizer/solver/ConferenceConstraintProvider.java` — the constraints (self-describing).
- `adapter/out/optimizer/TimefoldConstraintCatalogOutAdapter.java` — derives the constraint catalogue
  + source code from the solver.
- `src/main/resources/prompts/explain-system.st` — explain prompt with `{constraints}`,
  `{constraintSource}` and `{solution}` placeholders.
- `adapter/in/mcp/` — MCP inbound adapter (`ConferenceMcpTools` `@Tool` methods, `McpServerConfig`).
- `application/workflow/PlanningSolutionWorkflow.java` — async optimize + persist orchestration.
- `src/main/resources/db/migration/` — Flyway migrations.
- `domain/` — `Talk`, `Timeslot`, `*Preset`, `PlanningSolution`, `Score`, `ConstraintMatch`.
