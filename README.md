# Threadome

Clothing Sustainability & Health Tracker. Enter a garment's fabric composition from its care tag (for example "45% Cotton, 20% Wool, 5% Elastane"), by typing it in or by uploading a photo of the tag, and the app scores how sustainable and how skin-friendly it is, explains why, and saves the scan to your history.

## Repo layout

| Folder      | What it is                                                 |
|-------------|------------------------------------------------------------|
| `backend/`  | Spring Boot 3 API (Java 21, Maven), runs on port 8080      |
| `frontend/` | React + Vite web app (plain JavaScript), runs on port 5173 |

## Prerequisites

- Java 21 (JDK)
- Node.js 20 or newer (with npm)

You don't need Maven installed: the backend ships with the Maven wrapper (`./mvnw`).

## Running locally

Start the backend and the frontend in two terminals.

**Backend**

```bash
cd backend
./mvnw spring-boot:run      # Windows: mvnw.cmd spring-boot:run
```

Check it's up: `curl http://localhost:8080/api/health` should print `{"status":"ok"}`.
The H2 database is stored in `backend/data/` (git-ignored), and its console is at http://localhost:8080/h2-console (JDBC URL `jdbc:h2:file:./data/tracker`, user `sa`, no password).

**Frontend**

```bash
cd frontend
npm install
npm run dev
```

Open http://localhost:5173. The New Scan page shows **Backend connected** when the backend is running and **Backend offline** when it isn't.

The frontend calls the backend at `http://localhost:8080` by default. To point it somewhere else, copy `frontend/.env.example` to `frontend/.env` and change `VITE_API_URL`.

## Materials table and seed data

The `materials` table is the fabric reference data the scoring uses. It has one row per fabric (17 fabrics plus an `Other / Unknown` fallback, from THREAD-11):

| Column | What it holds |
|---|---|
| `id` | Row number, assigned automatically |
| `name` | Fabric name, e.g. `Polyester` (unique) |
| `sustainability_score` | 0-100, higher is better: how little harm the fibre does to the environment |
| `health_score` | 0-100, higher is better: how safe and comfortable it is against skin |
| `sustainability_reason`, `health_reason` | One plain sentence explaining each score |

The two scores are worked out separately (see `docs/scoring-rubric.md`), so a fabric can score well on one and badly on the other.

**How seeding works:** [Flyway](https://documentation.red-gate.com/flyway) runs the SQL files in `backend/src/main/resources/db/migration/` in order when the backend starts. `V1__create_materials_table.sql` creates the table, and `V2__seed_materials.sql` inserts the rows. Flyway records which files it has already run, so each one runs only once per database. Hibernate is set to `ddl-auto=validate`: it checks that the table matches `material/Material.java` and refuses to start if it doesn't, but it never changes the table itself.

**Resetting your local database:** stop the backend, delete the database files with `rm backend/data/tracker*`, then start the backend again. Flyway rebuilds and reseeds everything. If startup fails with a Flyway error about a "non-empty schema", your database files are from before this change and need deleting the same way.

**Checking the seed data:** `cd backend && ./mvnw test -Dtest=MaterialSeedTest` checks that there are 18 rows, that Polyester scores 35 / 40, and that every score is between 0 and 100.

**Adding or changing a fabric:** don't edit `V2` once it has run. Flyway would notice the file changed and refuse to start. Add a new file instead, like `V3__add_tweed.sql` (with an `INSERT`) or `V3__update_cotton_scores.sql` (with an `UPDATE`), and update `EXPECTED_FABRIC_COUNT` in `MaterialSeedTest` if the number of rows changes.

## Running tests

```bash
cd backend && ./mvnw test
cd frontend && npm test          # watch mode; use `npm test -- --run` for a single run
cd frontend && npm run lint
```

CI (`.github/workflows/ci.yml`) runs the backend tests, and the frontend lint, tests and build, on every pull request and on every push to `main`.

## Shared conventions

Every Jira ticket assumes these, so please stick to them:

- **Backend:** base package `com.threadome.tracker`, with feature subpackages (`material`, `scoring`, `scan`, `user`, `ocr`, `config`, `common`). Spring Web, Spring Data JPA and Bean Validation, with an H2 file database in dev.
- **API:** all endpoints live under `/api`. Errors are JSON: `{"error": "short message", "details": ["field-level message", ...]}`, with 400 for bad input and 404 for missing records. Throw `IllegalArgumentException` or `NotFoundException` and `ApiExceptionHandler` formats the response.
- **CORS:** `config/WebConfig.java` lets `http://localhost:5173` call `/api/**` with GET, POST, PUT and DELETE.
- **Frontend:** React 18 + Vite in plain JavaScript, with React Router. Every HTTP call goes through `src/api/client.js` (`apiGet`, `apiPost`, `apiDelete`), which throws an `Error` carrying the backend's `error` and `details` when a request fails.
- **Scores:** integers from 0 to 100 where higher is better. Ratings: 80-100 Excellent, 60-79 Good, 40-59 Fair, 20-39 Poor, 0-19 Very poor.
- **Tests:** JUnit 5 + Spring Boot Test on the backend, Vitest + React Testing Library on the frontend.

## Working together

- One branch per Jira ticket, named like `feature/THREAD-12-short-name`.
- Open a pull request into `main` and fill in the template. Every PR needs at least one review and green CI before it's merged.
