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

## Continuous integration

GitHub Actions runs automated verification on a GitHub-hosted `ubuntu-latest` runner via the **Java CI** workflow (`.github/workflows/ci.yml`). CI only builds and tests — it never deploys the application.

- **Triggers and permissions:** pushes to `main`, pull requests targeting `main` (never `pull_request_target`), and manual `workflow_dispatch` runs. Token permissions are restricted to `contents: read` and the job timeout is 15 minutes.
- **Toolchain:** Eclipse Temurin JDK 17 via `actions/setup-java@v6` with `cache: maven` (Maven dependency caching), after `actions/checkout@v7`.
- **MySQL service:** an ephemeral `mysql:8.4` service container with an explicit loopback port binding (`ports: ['127.0.0.1:3306:3306']`, publishing container port 3306 on host `127.0.0.1:3306` rather than all host interfaces), configured with Docker health checks (`mysqladmin ping -h 127.0.0.1 --silent`, 30 s start period, 5 s interval, 20 retries). GitHub waits for a healthy container, and a `Verify MySQL is ready` step also confirms TCP connectivity on `127.0.0.1:3306` before Maven runs. No external database is used.
- **Isolated database and non-root user:** the MySQL container entrypoint creates database `agri_ci_test` and non-root user `agri_ci`, granting privileges on `agri_ci_test` only. Passwords (`ci_only_mysql_password` for `agri_ci` and `ci_only_root_password` for root) are disposable CI-only credentials for that throwaway container — no repository secrets, GitHub Secrets or production credentials are used.
- **Test command and environment:** `mvn -B -ntp clean verify` runs with step-scoped variables:
  - `IT_DB_URL=jdbc:mysql://127.0.0.1:3306/agri_ci_test?allowPublicKeyRetrieval=true`
  - `IT_DB_USER=agri_ci`
  - `IT_DB_PASSWORD=ci_only_mysql_password`
  - `IT_DB_RESET=true` (explicitly resets the isolated database before each integration test class)

  `agri_ci_test` passes `IntegrationSupport`'s `test` database-name guard, and `IT_DB_URL` points only to the local service container. Because both `IT_DB_URL` and `IT_DB_RESET` are set in the CI step, `Assumptions.assumeTrue(IntegrationSupport.configured(), ...)` never skips integration tests for missing configuration.
- **Skip and absence prevention:** after Maven runs, a step with `if: always()` parses `target/surefire-reports/TEST-*.xml` and `target/failsafe-reports/TEST-*.xml` and exits non-zero if:
  - any Surefire or Failsafe XML report is malformed, unreadable, has an unexpected root element, contains no `<testsuite>` entries, or has non-integer/negative count attributes;
  - Surefire XML reports are absent, report 0 unit tests, skip any unit test, or record failures/errors;
  - Failsafe XML reports or any of the three expected integration suites (`DbIntegrationIT`, `ApiWorkflowIT`, `ApiReportsAndErrorsIT`) are missing;
  - any integration suite executed 0 tests or skipped any test (assumption skips fail CI);
  - fewer than the baseline minimum of 16 integration tests ran (a minimum floor, **not** an exact total — future test additions are allowed); or
  - integration failures or errors are recorded in XML.
- **Test summary and artifacts:** the same step always writes a Markdown table to the GitHub job summary showing actual passed, failed, errored and skipped counts for unit tests, integration tests and the overall total. Surefire and Failsafe `TEST-*.xml` reports are uploaded via `actions/upload-artifact@v7` as the `test-reports` artifact with a **7-day retention period**, including on failure (`if: always()`).

**GitHub CI status:** no GitHub Actions run has been observed yet at the time of writing, so GitHub CI is not claimed to have passed. Check the [Java CI workflow runs](https://github.com/Vedant2426/agri-supply-chain/actions/workflows/ci.yml) or the README status badge for live results.

## Verified environment and actual results

The following results were obtained locally on a fresh isolated MySQL **8.4.7** instance (InnoDB, `utf8mb4`) using Maven **3.9.16**, JUnit **5.11.4**, MySQL Connector/J **9.3.0**, and a JDK compiling with `--release 17`. Local tools were used without installing system-wide packages or changing system configuration.

| Command | Result |
|---|---|
| `mvn clean test` | **23 tests passed**, 0 failures, 0 errors, 0 skipped — BUILD SUCCESS |
| `mvn clean package` | unit tests passed, `target/agri-supply-chain.jar` produced — BUILD SUCCESS |
| `mvn clean verify` (with `IT_DB_*`, `IT_DB_RESET=true`) | **23 unit + 16 integration tests = 39 passed**, 0 failures, 0 errors, 0 skipped — BUILD SUCCESS |

In addition, 50 end-to-end HTTP/CLI checks were run against the shaded executable JAR on a separate isolated database (`agri_cli_verify`): startup and auto-seeding (20/15/40/12/35/25 rows), non-destructive restart, all six entity CRUD workflows, duplicate transport `409`, all ten reports, dashboard/options, search/status filters, static frontend and CSV asset, refused `--reset-db` without `--confirm-reset`, explicit reset, localhost bind, and no password printed in logs. All 50 passed.

No code coverage percentages are claimed. On a machine with JDK 17+, Maven 3.6+ and MySQL 8, `mvn clean verify` with `IT_DB_*` set reproduces the automated suite; results depend on the local MySQL version and environment.
