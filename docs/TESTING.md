# Testing

The project uses JUnit 5 with a strict split between database-free unit tests and live-MySQL integration tests, enforced by Maven Surefire (`*Test.java`) and Failsafe (`*IT.java`).

## Test organization

| Suite | Files | Tests | Needs MySQL |
|---|---|---|---|
| Unit (`*Test.java`) | `config/AppConfigTest`, `dao/TransportDaoTest`, `db/SchemaInitializerTest`, `db/SqlErrorsTest`, `web/ApiRouterTest`, `web/FormsTest`, `web/HttpTest`, `web/JsonTest` | 23 | No |
| Integration (`*IT.java`) | `db/DbIntegrationIT`, `ApiWorkflowIT`, `ApiReportsAndErrorsIT` | 16 | Yes |

Two non-test helpers under `src/test/java/com/vpkbiet/agri/` support the suite: `IntegrationSupport` (environment configuration and database isolation guard) and `HttpTestHarness` (starts a real `Server` in-process on a requested port for HTTP-level tests).

**Unit test coverage:** form validation (required text, lengths, 10–15 digit phones, `DECIMAL(10,2)` quantities, ISO dates, status choices), config loading and JDBC URL redaction, MySQL error-code translation, SQL parsing of the fixed transport query, schema initialization logic, JSON/form encoding and API routing edge cases.

**Integration test coverage:** connection-pool borrow/release/stale-replacement/concurrency/close-and-reinitialise cycles, fresh schema creation with seeded rows in all six tables (147 rows in `sql/02_seed_data.sql`), FK/UNIQUE/CHECK enforcement (MySQL error codes 1451, 1452, 1062, 3819), full six-entity CRUD over real HTTP, duplicate transport `409`, all ten reports returning rows, dashboard/options, static frontend and client-side CSV export markup, and 400/404/405/409/500 error handling including generic 500 responses.

## Running unit tests

No database is required:

```bash
mvn clean test
```

## Running integration tests

Integration tests are skipped unless all three `IT_DB_*` variables are set; each test class begins with `Assumptions.assumeTrue(IntegrationSupport.configured(), ...)`, so `mvn test` never touches a database and `mvn verify` without `IT_DB_*` reports the 16 integration tests as skipped.

Create a **new, isolated MySQL 8 development database** and a dedicated test user first, then run:

```bash
export IT_DB_URL='jdbc:mysql://127.0.0.1:3306/agri_it_dev?allowPublicKeyRetrieval=true'
export IT_DB_USER=agri_test
export IT_DB_PASSWORD=YOUR_TEST_PASSWORD
export IT_DB_RESET=true        # optional: explicitly reset the isolated test database

mvn clean verify
```

`IT_DB_RESET=true` runs the destructive reset script before each test class so runs are repeatable. Without it, `initializeIfFresh()` only creates tables on an empty database and leaves existing rows alone.

### Isolation guards

- `IntegrationSupport` requires `IT_DB_URL`, `IT_DB_USER` and `IT_DB_PASSWORD`.
- The database name extracted from `IT_DB_URL` must contain `it`, `test` or `verify` (case-insensitive); anything else fails immediately rather than risking a reset of a real database.
- Tests use `SERVER_HOST=127.0.0.1` (set by `IntegrationSupport.config()`) and start `HttpTestHarness` on requested ports `18080` (`ApiWorkflowIT`) and `18090` (`ApiReportsAndErrorsIT`), with `Server` falling back to the next free port if busy (up to 20 attempts). Each HTTP test class starts its own server in `@BeforeAll`; `HttpTestHarness.close()` does not stop the server, so test HTTP servers run until the test JVM exits.
- Integration credentials are passed via environment variables only — never committed to the repository.

## Verified environment and actual results

The following results were obtained locally on a fresh isolated MySQL **8.4.7** instance (InnoDB, `utf8mb4`) using Maven **3.9.16**, JUnit **5.11.4**, MySQL Connector/J **9.3.0**, and a JDK compiling with `--release 17`. Local tools were used without installing system-wide packages or changing system configuration.

| Command | Result |
|---|---|
| `mvn clean test` | **23 tests passed**, 0 failures, 0 errors, 0 skipped — BUILD SUCCESS |
| `mvn clean package` | unit tests passed, `target/agri-supply-chain.jar` produced — BUILD SUCCESS |
| `mvn clean verify` (with `IT_DB_*`, `IT_DB_RESET=true`) | **23 unit + 16 integration tests = 39 passed**, 0 failures, 0 errors, 0 skipped — BUILD SUCCESS |

In addition, 50 end-to-end HTTP/CLI checks were run against the shaded executable JAR on a separate isolated database (`agri_cli_verify`): startup and auto-seeding (20/15/40/12/35/25 rows), non-destructive restart, all six entity CRUD workflows, duplicate transport `409`, all ten reports, dashboard/options, search/status filters, static frontend and CSV asset, refused `--reset-db` without `--confirm-reset`, explicit reset, localhost bind, and no password printed in logs. All 50 passed.

No code coverage percentages are claimed. On a machine with JDK 17+, Maven 3.6+ and MySQL 8, `mvn clean verify` with `IT_DB_*` set reproduces the automated suite; results depend on the local MySQL version and environment.
