# CLAUDE.md

Guidance for Claude Code (claude.ai/code) when working in this repository.

> Update this file only for something essential: a new architectural pattern, a cross-cutting convention, or a non-obvious invariant that would otherwise cause bugs. Skip it for feature details, styling, tweaks, and anything the code already makes clear.

## Project Overview

Flashcards in Space is a spaced repetition flashcard web app with a space theme. Users create flashcard sets with front/back sides, and the app generates a study schedule ("Lightspeed Schedule") that determines which flashcard stages to review on each day.

- **Backend**: Kotlin + Spring Boot 4, JPA/Hibernate 7, Jackson 3, PostgreSQL, Liquibase. JDK 25.
- **Frontend**: Vue 3 + TypeScript, Pinia, Vue Router, Vite, Axios. No UI framework — components are built from scratch.
- **Auth**: stateless JWT, email verification via Brevo.
- **Build**: Gradle with node-gradle plugin; the frontend builds into `build/resources/main/static/`.

## Commands

```bash
./gradlew build          # frontend + backend
./gradlew compileKotlin  # backend only
./gradlew boundariesTest  # src/test/boundaries: which domain may import which
./gradlew test           # src/test/unit: backend JUnit + frontend Vitest
./gradlew integrationTest  # src/test/integration: @IntegrationTest, real PostgreSQL, needs Docker (build runs all three)
./gradlew :e2e:playwright  # e2e/tests: Playwright, the whole app in Chromium, needs Docker; not a part of build
./gradlew test --tests "com.github.elimxim.flashcardsinspace.flashcards.chrono.lightspeed.LightspeedServiceTest"

# frontend via Gradle: npmRunBuild, npmRunTest, npmRunLint, npmRunTypeCheck (the last two check e2e/ too)
# frontend directly (from frontend/): npm run dev|build|test|lint|lint-fix|type-check
# end-to-end directly (from e2e/): npm run test|ui|report|lint|lint-fix|type-check
```

## Architecture

The backend has a **domain** structure, the frontend a **feature-based** one. Both group code by topic, not by layer, so there are no `entity/`, `service/`, `components/` or `stores/` folders. Imports between the folders are checked, on both sides.

### Backend: domains

In `src/main/kotlin/com/github/elimxim/flashcardsinspace/`:

- `language`, `user` (the account), `auth` (sign-up, login, JWT, `verification/` codes)
- `flashcards` — the core: flashcards, `set/`, `chrono/` (timeline, Lightspeed Schedule, day streak, suspending), `audio/`, `picture/`
- `review` — review sessions, saving answers, quizzes
- `tasks` — user tasks (the launch schedule) and the `engine/` that runs them
- `site` — the index page and its SEO tags
- `db` — data migrations written in Kotlin
- `shared` — the base without domain knowledge (errors, validation, locks, mail, web setup)

Rules:
- `review` and `tasks` use `flashcards`, never the other way round or each other; `shared` uses no domain. `DomainImportsTest` holds the full list, and a folder missing there may use only `shared`.
- A domain keeps its entity, repository, service and controller side by side; split a crowded one by topic. Its tests are in the same folder under `src/test/unit` and `src/test/integration`.
- Requests are in `…Requests.kt` with their `normalize()` and `toValid()`, DTOs in `…Dto.kt` with their `toDto()`.
- When something in one domain must reach another that it can't import, it declares an interface and the others implement it: through `FlashcardSetCleanup`, `review` and `tasks` clean up when a set is archived or deleted.

URL patterns: `/api/**` authenticated, `/api-public/**` public, `/auth/**` auth. `IndexPageController` serves `index.html` (via `IndexPageRenderer`, which sets per-page SEO head tags from `PageHeads.kt`) only for the paths it lists explicitly — a new Vue route must be added there too, or it 404s on reload. `IndexPageControllerTest` checks the two lists match.

### Frontend: features

In `frontend/src/features/`:

- `flashcards` — the core: models, stages, due rules, stores, editors, `chrono/`, `audio/`, `picture/`
- `review` — review pages (`lightspeed/`, `quiz/`, `special/`), sessions, saving answers
- `gallery` — the flashcards gallery and the Waiting Room
- `calendar`, `control-panel` (the main page, its sidebar and widgets)
- `auth` (login pages), `user` (the account page), `site` (public pages)

Next to it, `shared/` has what knows no feature (API clients, the logged-in user, languages, UI components, logger), and `router/` the routes.

Rules:
- `shared` imports neither features nor the router, and `flashcards` no other feature. ESLint checks this, with the full list in `featureImports` (`eslint.config.ts`).
- A feature keeps its pages, components, stores, API calls and logic side by side. Domain logic goes into its own `.ts` file with tests in `__tests__/`; a helper that only one component needs stays in that component.
- **Stores** (Pinia, `…-store.ts`) hold shared state and are the place components exchange data; a store never calls the API. It is loaded by a function in a `…-loading.ts` file, and components send their own create/update/delete requests, then put the result in the store.
- **Requests** are functions in `…-api.ts` files, on top of the Axios clients in `shared/api/clients/`: `api-client.ts` (authenticated), `auth-client.ts`, `public-api-client.ts`. `shared/api/token-refresh.ts` refreshes the JWT.

## Key Domain Concepts

**Flashcard Stages**: WR → S1 → … → S7 → SP (Outer space). New flashcards are created in WR (the Waiting Room) and stay there until moved to S1; like SP it is stored and never scheduled. The review types keep the long names (WAITING_ROOM, OUTER_SPACE), so never compare a stage name with a review type. AT (Attempted) is not stored: it is an S1 flashcard reviewed on the day (`flashcardStageOn`).

**Drafts**: A flashcard added in the app is a draft (`flashcard.draft`) until its audio and pictures are uploaded; the last request, `PUT …/publish`, makes it a real one. Only the server knows drafts: it never returns or counts them, so every new query over flashcards or their media must skip them. `getInSet` finds one only with `draftAllowed`, for publishing, the text and the media uploads. An abandoned draft stays until its set is deleted.

**Chronodays**: Days in a set's timeline, from its creation: a CREATED day, PRELAUNCH days, then INITIAL on the first move to S1. Only the server sets these three, and the Lightspeed Schedule (stages, sequence numbers) starts at INITIAL. Later days are NOT_STARTED, IN_PROGRESS, COMPLETED or OFF (suspended). A set started on its creation day has CREATED and INITIAL on one date, so never order or look up chronodays by date alone: use `sortedChronologically()` / `lastChronoday()` on the backend, and the last day on a date on the frontend.

**Due flashcards**: a stage on today's chronoday isn't enough — S3+ flashcards are due only after resting `minDaysInStage` days since `lastReviewDate` (`flashcard-due.ts`). Get due flashcards and counts from `createReviewQueue` / `calcStageReviews` (or `isFlashcardDue` for one flashcard on a given day), never by filtering on `currDay.stages` alone.

**Day Streak**: Consecutive learning days. OFF days don't break it; IN_PROGRESS days do.

**Review Sessions**: LIGHTSPEED, WAITING_ROOM, ATTEMPTED, OUTER_SPACE, QUIZ, SELECTED (flashcards picked in the gallery or the Waiting Room).

- Pages never call the session endpoints directly — each owns one `ReviewSessionAttendant` (`review-session-attendant.ts`): `create`/`loadOrCreate` on start, `track(id)` once a flashcard is reviewed (in Lightspeed, after its write succeeds), `flush({ all: true })` to finish. The one exception is a quiz's next round, which `QuizReviewPage` creates as a child session itself.
- Session metadata depends on the type: QUIZ carries `QuizMetadata`, SELECTED `SelectedMetadata`, the rest none. On the frontend `ReviewSession` is a union keyed on `type`, so narrow on `type` before reading `metadata`; on the backend each kind is a `ReviewSessionMetadata` subtype with its own `toDto` branch. A request names its metadata `type` too (`ReviewSessionMetadataRequest`), and the service rejects one of another session type.
- Everything a review page needs is in its query (`sessionType`, `sessionId`, `stages`, `reversed`, `flashcardIds`, `returnTo`), so a reload restarts the same review. `returnTo` is the route name to leave to (default: the control panel).
- No session, no review: when `create`/`loadOrCreate` leaves `sessionId` empty, the page shows `ReviewUnavailable` instead of starting.
- A session is finished only by `finishReview()` (exit button, `onBeforeRouteLeave`, `onUnmounted`), and only once — a repeated finish changes nothing and gets a 204, as PATCHes are retried. `clear()` and `destroyReviewStore` go in `onUnmounted`, not the route guard.
- Every review saves in the background through the one queue in `flashcard-progress-sync.ts`: the page's `send` saves a batch with `attendant.update` (flashcard reviews and session in one bulk request). Outside Lightspeed a bulk never changes stages (`toStage` equals `fromStage`): the server only adds to `timesReviewed` and the review history, once per session, and leaves `lastReviewDate` alone. `flush()` it before finishing the session or starting a quiz's next round.
- Lightspeed answers never wait for the server: they go into a `createProgressSync` queue, which sends them in the background as bulk updates, one request at a time, latest answer per flashcard. The client sends only `reviewDate`, `fromStage` and `toStage`; the server fills the stage, review history (it keeps the stage reviewed at, `fromStage`), `timesReviewed`, `timesAttempted` and `lastReviewDate`, and ignores an exact repeat, as PUTs are retried. Text edits (`FlashcardContentUpdateRequest`) never carry progress. Each bulk carries the session update from `attendant.attach(ids)` (the session in the URL + `sessionRequest`, same transaction), which must name every flashcard of the bulk. The store and `attendant.track` are updated only after the bulk is saved, and `finishReview` must `flush()` it before finishing the session or completing the day.
- In review, media (audio/pictures) is fetched only by the review store's `FlashcardMediaPrefetcher`. Elsewhere (e.g. the gallery) use `fetchFlashcardMedia`, which the prefetcher is built on.
- Reverse mode (front/back swapped) reaches the review page only as the `?reversed=true` query param. The control panel saves it per flashcard set and session type in a cookie via `useReverseMode`; the gallery's Review Selected modal asks each time and saves nothing.

## Backend Notes

- **Database**: PostgreSQL, `ddl-auto: validate`. Liquibase changesets in `src/main/resources/db/changelog/changeset/`; migrate data with Liquibase changes (`update`, `delete`) rather than raw SQL, or in Kotlin in `db/`.
- **Timezone**: UTC enforced at app startup; user-facing conversion happens at the presentation layer only.
- **Caching**: Caffeine in-memory cache (`shared/CacheConfig.kt`).
- **User input**: a controller calls `normalize()` on every request before the service gets it. Text is stored as typed, not sanitized, and Vue escapes it on output, so never render it with `v-html`. Log raw input only through `escapeJava()`, and emails or tokens through `maskSecret()`.
- **Access checks**: `SecurityConfig` checks the set in `/api/flashcard-sets/{setId}/**` (verified email, owner, not archived) before a controller runs, and denies every `/api/**` path without a rule, so a new top-level path needs one there. Ids are guessable numbers, so services look up everything by its id **and** its parent (`getInSet`, `getAllInSet`, `getEntity(setId, id)`), wherever the id came from. The repositories of what belongs to a set extend `Repository`, not `JpaRepository`, so there is no plain `findById`; `UserTaskRepository` has one only for the task engine. Ids that are saved without loading, like a session's `flashcardIds`, need their own check. An archived set returns 404 everywhere except on removal; `ArchivedFlashcardSetIntegrationTest` fails for a new endpoint without this check.
- **Virtual threads**: enabled.
- **Nested validation**: put `@Valid` on the type argument (`List<@Valid Item>`), not the list. This only works because of the `-Xemit-jvm-type-annotations` compiler flag; without it, list items silently stop being validated.
- **PATCH, not PUT, for partial updates**: a missing field means "don't change", so the frontend sends only what was edited, or an old tab writes back old values. PUT is left for the timezone, the review answers and publishing a draft. The frontend retries both, so repeating a request must give the same result.
- **Constraints check format only**: a request constraint checks what its `toValid()` mapping needs to convert the raw request (required fields, patterns, enum names). Rules across values (duplicates, limits that depend on another field) go in the service layer.
- **`HttpException` must stay unchecked** (extends `RuntimeException`): `@Transactional` rolls back only on unchecked exceptions, so a checked one would commit whatever a service wrote before throwing it.
- **User tasks** (`tasks/`, e.g. the Waiting Room launch schedule): `UserTaskEngine` polls at each schedule mark (UTC) and runs the tasks whose `next_run_at` is due. Claiming a task moves `next_run_at` on before it runs, so a run cut short by a restart is lost, never repeated. Users write only `user_task` (`@Version` bumps on every change); only the engine writes `user_task_state`, under the task's lock (except a new task's state, saved already in sync), and each poll heals states whose `task_version` or `timezone` fell behind. Every decision about `next_run_at` and `failed_attempts` goes through `UserTaskUtils.kt`; never set `next_run_at` from a user action — show a stale state through `healedStateCopy`. Limits and timing come from `UserTaskProperties` (`app.tasks.*`, validated at startup), not from the task. Tests run with `app.tasks.enabled: false`.
- **Locks are in-process** (`EntityLocks.kt`, single app instance, no DB row locks). A change that two requests could make twice (a new day, a session update, an upload) takes `withFlashcardSetLock`. Take a lock outside the transaction it guards — `withFlashcardSetLock(setId) { transactionTemplate.execute { … } }`, never inside a `@Transactional` method — or it's released before the commit. A lock not acquired within 10 s throws `LockTimeoutException` (a 500).
- **Jackson 3 only**: import from `tools.jackson.*` (annotations stay in `com.fasterxml.jackson.annotation`). Jackson 2 is on the runtime classpath only because jjwt needs it — Spring ignores Jackson 2 serializers, so a `com.fasterxml.jackson.databind` import silently does nothing.

## Testing

**Backend**: JUnit 5 + AssertJ + MockK (`io.mockk:mockk`). `spring-boot-starter-test` also provides `@MockitoBean` + `org.mockito.kotlin` for Spring context tests. `@WebMvcTest` and `@AutoConfigureMockMvc` live in `spring-boot-starter-webmvc-test`.

- Pure unit tests (services, validators): instantiate the class directly, no Spring context. Use MockK.
- Controller tests (`@WebMvcTest`): `@MockitoBean` the service under test plus `JwtService` and `UserRepository` — `SecurityConfig` defines `@Bean` methods that inject the latter two even when `app.security.enabled=false`. Set the principal with `SecurityMockMvcRequestPostProcessors.user(mockUser)`.
- To disable the JWT filter chain in `@WebMvcTest`, set `app.security.enabled=false` via `@TestPropertySource`. `SecurityProperties` binding still requires all `app.security.*` sub-properties (jwt, verification-tokens) to be present.

**End-to-end**: Playwright (TypeScript) in `e2e/`, a Gradle project of its own that runs the whole app. `e2e/CLAUDE.md` says how to write and maintain the tests, `e2e/SPECS.md` lists every scenario and its test.

- The tests find elements by role and accessible name, so every button, input, toggle and window needs one: `AwesomeButton` takes it from `tooltip` or `label`, inputs from `placeholder`, `Toggle` from its slot or `label`, `Modal` from `title` or `label`.

**Frontend**: Vitest, pure unit tests only — no HTTP mocking library in use.

## Frontend Code Style

- **No semicolons** in `.ts` and `.vue` files — ESLint forbids it.
- **No `any` type** — ESLint forbids it. Use explicit types, generics, or a named alias with a targeted `as` cast where a heterogeneous collection forces it.
- **Nullable server fields are `T | null`**, never optional or `undefined`: the server sends every field, empty ones as `null`. Compare them with `null` — TypeScript accepts `=== undefined` on them, though it is never true. `undefined` is for frontend-only values that are not there.
- **Never use the server's `errorCode` in a condition**: it carries no business logic and is only shown. Use the HTTP status.
- **Globally registered components** (registered via `app.component(...)` in `main.ts`) must be declared in `env.d.ts` under `declare module 'vue' { interface GlobalComponents { ... } }`. Locally imported SFCs need nothing — the import is the registration. Without the declaration neither `vue-tsc` nor the IDE type-checks the tag's props.

## Dev Environment

Vite dev server (port 5174) proxies `/api`, `/api-public`, `/auth`, and `/actuator` to the backend on port 8442.

Runtime config lives in `props/` (sibling to `src/`), passed via `--spring.config.additional-location=file:props/`: `application.yaml` (production, env-var placeholders), `application-dev.yaml` (`dev` profile overrides), and `postgresql.conf`. The release workflow copies only `application.yaml` and does not activate the `dev` profile, so `application-dev.yaml` is safe for local-only settings.
