# Architecture

The application is a single Java 17 process packaged as an executable JAR. It serves static frontend files and a form-encoded JSON API over the JDK's built-in HTTP server, and talks directly to MySQL 8 through JDBC. There is no servlet container, ORM or Spring framework.

## Application layers

```mermaid
flowchart TB
    subgraph Client["Browser"]
        UI["HTML / CSS / vanilla JavaScript<br/>8 pages + shared app.js"]
    end

    subgraph App["Java 17 process - agri-supply-chain.jar"]
        Boot["App.java<br/>CLI args, config validation, startup init"]
        Server["Server.java<br/>HttpServer, static files, error boundaries"]
        Router["ApiRouter.java<br/>route dispatch, business rules"]
        Forms["Forms.java<br/>server-side input validation"]
        DAO["DAO layer<br/>Farmer / Crop / Buyer / Production / Order / Transport<br/>DashboardDao, ReportDao"]
        DB["db layer<br/>Db connection pool, SchemaInitializer, SqlErrors"]
        Util["web helpers<br/>Http, Json, ApiException"]
    end

    MySQL[("MySQL 8 / InnoDB<br/>six tables")]

    UI -->|"HTTP GET / POST / PUT / DELETE"| Server
    Boot --> Server
    Boot --> DB
    Server --> Router
    Server --> Util
    Router --> Forms
    Router --> DAO
    DAO --> DB
    DB --> MySQL
```

| Layer | Classes | Responsibility |
|---|---|---|
| Entry point | `App` | Parse `--port`, `--reset-db`, `--confirm-reset`; load `AppConfig`; initialize schema; start `Server`. |
| Configuration | `AppConfig` | Read env vars (`DB_URL`, `DB_USER`, `DB_PASSWORD`, `SERVER_HOST`, `SERVER_PORT`) with fallback to an optional local `db.properties`. Validate required settings, host/port and JDBC URL; add safe JDBC defaults; redact URLs for logging. |
| HTTP boundary | `Server` | Bind `HttpServer` (default `127.0.0.1:8080`, up to 20 port attempts); 16-thread executor; dispatch `/api` and static resources from `web` inside the JAR; shutdown hook closes the pool. |
| Routing | `ApiRouter` | Map method + path to entity/report handlers; enforce business rules such as future-date rejection and one transport per order. |
| Validation | `Forms`, `ApiException` | Validate required text, lengths, positive IDs, `DECIMAL(10,2)` quantities, ISO dates and status whitelists; signal HTTP errors with readable messages. |
| Data access | eight DAOs (six entity DAOs, `DashboardDao`, `ReportDao`), shared `DaoSupport` helper, six model records | Typed `PreparedStatement` SQL, mapping `ResultSet` rows to Java records or maps. `ReportDao` uses a fixed query whitelist; `DashboardDao` computes aggregates. |
| Database plumbing | `Db`, `SchemaInitializer`, `SqlErrors` | Bounded JDBC connection pool, non-destructive schema setup and opt-in reset, MySQL error-code translation. |
| Web helpers | `Http`, `Json` | UTF-8 form decoding, response headers, minimal JSON serialization. |

## Request lifecycle

1. **Static request (`GET /`, `/farmers.html`, `/css/app.css`, `/js/app.js`, ...):** `Server.handleStatic` accepts `GET` and `HEAD`, loads the resource from the JAR classpath and sets its MIME type, or returns a 404 HTML page. Paths containing `..` return 400 JSON, other methods return 405 JSON, and responses sent via `Http.send` (errors and API responses, but not 200 static assets) carry `Cache-Control: no-store` and `X-Content-Type-Options: nosniff`.
2. **API request (`/api/...`):** `Server.handleApi` parses the query string and, for `POST`/`PUT`/`PATCH`, URL-decodes the `application/x-www-form-urlencoded` body as UTF-8.
3. **Dispatch:** `ApiRouter.handle` splits the path into a resource and optional positive integer ID, rejects unsupported methods with 405 and unknown routes with 404.
4. **Validation and business rules:** `Forms` validates field values (400 on failure). `ApiRouter` additionally rejects future production/order dates and refuses a second transport record for an existing order (409).
5. **Persistence:** the DAO borrows a connection from `Db`, executes a `PreparedStatement`, maps the result to a record/list/map, and releases the connection in a `finally` block.
6. **Response:** `Json` serializes the result (camelCase keys for model records; SQL column labels for report rows) and `Http.sendJson` responds with 200 and `application/json; charset=utf-8`.

## Database connection lifecycle

- `Db.init` loads the MySQL JDBC driver and opens 8 pooled `Connection`s kept in an `ArrayBlockingQueue`.
- `Db.get()` polls an idle connection for up to 100 ms, validates it with `isClosed()` / `isValid(2)`, and discards stale ones. If no idle connection is available, it opens a replacement up to a hard cap of 16 total connections; when the cap is reached it waits up to 5 seconds for a return before throwing a pool-exhaustion `SQLException`.
- `Db.release()` restores `autoCommit = true`, returns healthy connections to the idle queue, or closes them if the pool is full or shut down. Callers always release in `finally` blocks.
- Driver URL defaults added by `AppConfig.normaliseUrl` are `characterEncoding=UTF-8`, `connectTimeout=5000` and `socketTimeout=30000`. TLS, public-key retrieval and timezone options are left to the user's `DB_URL` rather than forced globally.
- `SchemaInitializer.initializeIfFresh()` checks `information_schema.tables` for the `farmer` table and runs `01_schema.sql` and `02_seed_data.sql` only when absent. `reset()` (only after explicit opt-in) runs `99_reset_database.sql` before recreating and seeding.
- Startup prints `AppConfig.safeJdbcUrl()` (passwords redacted) and never prints `DB_PASSWORD`.

## Validation and exception handling

| Error source | Mechanism | Client result |
|---|---|---|
| Missing/invalid config | `AppConfig.load` | Startup fails with a message listing missing env vars; no password printed. |
| Invalid form values | `Forms` -> `ApiException(400)` | `{"error":"...","success":false}` with status 400. |
| Unknown route or ID | `ApiRouter` -> `ApiException(404)` | Status 404 with a readable message. |
| Wrong HTTP method | `ApiRouter` -> `ApiException(405)` | Status 405. |
| Duplicate transport / constrained delete / duplicate crop name | `ApiRouter` business check or `SqlErrors` mapping of MySQL 1062/1451 | Status 409 with a readable message. |
| Missing FK / CHECK / out-of-range / data too long | `SqlErrors` mapping of MySQL 1452/3819/1264/1406/1048 | Status 400 with a readable message. |
| Unmapped `SQLException` | logged to stderr, generic `SqlErrors` response | 500 `Database error. Check the server logs for details.` |
| Unhandled exception in `Server.handleApi` | logged with stack trace to stderr | 500 `Unexpected server error. Check the server logs for details.` |

Internal SQL text, table names and exception messages are never included in client-facing 500 responses. Static 404 responses return an HTML page with a link back to the dashboard.

## Technical design decisions

- **Plain JDBC and visible SQL:** keeps every query in the DAO layer so relationships, joins and constraints remain explicit and inspectable.
- **Parameterized statements everywhere:** including `LIKE` search terms and all IDs; report selection uses an immutable whitelist of keys in `ReportDao` rather than accepting SQL from the client.
- **Small bounded pool instead of a library:** sufficient for a local demonstration app while still handling stale connections and concurrent requests without unbounded connection growth.
- **Validation at two layers:** `Forms` provides fast, readable feedback; database `CHECK`/FK/`UNIQUE` constraints protect data integrity for any writer.
- **Non-destructive by default:** existing databases are never dropped or truncated during normal startup; destructive reset is an explicit, separate action.
- **Localhost-only binding:** because this demonstration app has no authentication, `SERVER_HOST` defaults to `127.0.0.1`.

For endpoint details see [API documentation](API.md), for schema details see [Database design](DATABASE_DESIGN.md), and for verification see [Testing documentation](TESTING.md).
