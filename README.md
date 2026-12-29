# Agriculture Supply Chain Management System

A Java-based supply chain management application built with JDBC and MySQL to manage agricultural production, buyers, orders, transportation and analytical reporting.

The backend is a standalone Java 17 HTTP service with plain JDBC (no ORM, no framework, no servlet container). All SQL lives in the DAO classes and versioned scripts under `sql/`. The browser frontend is vanilla HTML, CSS and JavaScript with no external dependencies.

[![Java CI](https://github.com/Vedant2426/agri-supply-chain/actions/workflows/ci.yml/badge.svg)](https://github.com/Vedant2426/agri-supply-chain/actions/workflows/ci.yml)

![Java 17](https://img.shields.io/badge/Java-17-ED8B00?style=flat-square) ![MySQL](https://img.shields.io/badge/MySQL-8-4479A1?style=flat-square) ![JDBC](https://img.shields.io/badge/JDBC-plain_Java-007396?style=flat-square) ![Maven](https://img.shields.io/badge/Maven-build-C71A36?style=flat-square) ![JUnit 5](https://img.shields.io/badge/JUnit-5-25A162?style=flat-square)

## Application preview

![Dashboard](docs/screenshots/dashboard.png)

## Key features

- **Farmer management** — contact and village records with search and CRUD.
- **Crop management** — crop catalogue with category, season and unique names.
- **Production tracking** — farmer–crop production quantities and dates.
- **Buyer management** — buyer contact records with CRUD and search.
- **Order lifecycle management** — buyer, farmer, crop, quantity, date and status, with status filtering.
- **Transportation allocation** — one delivery per order, with vehicle, driver, route and delivery status.
- **Dashboard analytics** — entity counts, totals, status breakdowns, production-by-crop chart and recent orders.
- **SQL reporting and CSV export** — ten whitelisted aggregate SQL queries with UTF-8 CSV download.

## Architecture

```mermaid
flowchart LR
    B["Browser frontend<br/>HTML / CSS / vanilla JS"]

    subgraph JVM["Java 17 application - single shaded JAR"]
        S["Java HTTP Server<br/>com.sun.net.httpserver.HttpServer"]
        R["API routing and validation<br/>ApiRouter / Forms / ApiException"]
        D["Data access objects<br/>6 entity DAOs / DashboardDao / ReportDao"]
        P["JDBC connection pool<br/>Db / PreparedStatement / SqlErrors"]
    end

    M[("MySQL 8 database<br/>six tables")]

    B -->|"HTTP form-encoded requests"| S
    S -->|"static pages and assets"| B
    S -->|"/api/... dispatch"| R
    R --> D
    D --> P
    P -->|"JDBC over TCP"| M
```

Detailed layer responsibilities and request lifecycles are in [Architecture documentation](docs/ARCHITECTURE.md).

## Database design

```mermaid
erDiagram
    FARMER {
        int Farmer_ID PK
        string Name
        string Phone
        string Address
        string Village
    }

    CROP {
        int Crop_ID PK
        string Crop_Name UK
        string Category
        string Season
    }

    PRODUCTION {
        int Production_ID PK
        int Farmer_ID FK
        int Crop_ID FK
        decimal Quantity
        date Production_Date
    }

    BUYER {
        int Buyer_ID PK
        string Buyer_Name
        string Phone
        string Address
    }

    ORDERS {
        int Order_ID PK
        int Buyer_ID FK
        int Farmer_ID FK
        int Crop_ID FK
        decimal Quantity
        date Order_Date
        string Status
    }

    TRANSPORT {
        int Transport_ID PK
        int Order_ID FK, UK
        string Vehicle_No
        string Driver_Name
        string Source
        string Destination
        date Transport_Date
        string Delivery_Status
    }

    FARMER     ||--o{ PRODUCTION : "PRODUCES"
    CROP       ||--o{ PRODUCTION : "IS_USED_IN"
    BUYER      ||--o{ ORDERS     : "PLACES"
    FARMER     ||--o{ ORDERS     : "FULFILLS"
    CROP       ||--o{ ORDERS     : "IS_ORDERED_IN"
    ORDERS     ||--o| TRANSPORT  : "HAS_DELIVERY"
```

- **Six tables** in third normal form with surrogate integer primary keys and declared foreign keys.
- **Unique transport assignment:** `transport.Order_ID` is both a foreign key to `orders` and `UNIQUE`, enforcing the 1:1 order-to-delivery rule at the database level. The API also checks it first and returns `409 Conflict`.
- **Integrity constraints:** `CHECK (Quantity > 0)`, status and delivery-status whitelists, phone digit rules, and `ON DELETE RESTRICT` on master-data references (with `ON DELETE CASCADE` only for `transport -> orders`).

Full schema, indexes, normalization rationale and analytical queries: [Database design](docs/DATABASE_DESIGN.md).

## Engineering decisions

- **Framework-independent Java backend:** JDK `HttpServer` and `maven-shade-plugin` produce a single runnable JAR; the only runtime dependency is MySQL Connector/J.
- **Prepared statements:** all SQL statements use `PreparedStatement` with bound parameters, including search filters; report keys come from a fixed whitelist.
- **Connection pooling:** a small bounded pool in `Db.java` validates idle connections, discards stale ones and resets `autoCommit` on release.
- **Server-side validation:** `Forms.java` enforces text lengths, positive `DECIMAL(10,2)` quantities, ISO dates, status choices and 10–15 digit phone numbers before any SQL runs.
- **Database constraints:** foreign keys, `UNIQUE` and `CHECK` constraints are the final guarantee even for direct SQL writes.
- **Non-destructive initialization:** on an empty database, startup creates and seeds the six tables. Destructive reset requires explicit opt-in (`--reset-db --confirm-reset` or `sql/99_reset_database.sql`).
- **Error handling:** MySQL error codes are translated to readable messages by `SqlErrors.java`; unmapped exceptions are logged on the server and returned to clients as generic messages.

## Technology stack

| Layer | Technology |
|---|---|
| Language | Java 17 (`maven.compiler.release=17`) |
| HTTP | JDK built-in `com.sun.net.httpserver` |
| Persistence | Plain JDBC, MySQL Connector/J 9.3.0, MySQL 8 |
| Database | MySQL 8 / InnoDB / `utf8mb4`, six tables |
| Frontend | HTML5, CSS3, vanilla JavaScript (no CDN, no framework) |
| Build | Maven 3.6+, shaded executable JAR |
| Testing | JUnit 5 (Surefire unit tests, Failsafe integration tests) |

## Repository structure

```text
.
├── pom.xml
├── run.sh                        Linux/macOS launcher
├── run.bat                       Windows launcher
├── build-and-run.bat             Windows rebuild + launch
├── db.properties.example         local configuration template
├── .env.example                  environment variable template
├── sql/
│   ├── 00_create_database.sql    optional default database creation (CLI)
│   ├── 01_schema.sql             non-destructive six-table schema
│   ├── 02_seed_data.sql          synthetic demonstration data
│   ├── 03_reports_queries.sql    ten report queries, view and integrity checks
│   └── 99_reset_database.sql     explicit opt-in destructive reset
├── docs/
│   ├── ARCHITECTURE.md
│   ├── DATABASE_DESIGN.md
│   ├── API.md
│   ├── TESTING.md
│   ├── REPORT_NOTES.md
│   └── screenshots/
└── src/
    ├── main/java/com/vpkbiet/agri/
    │   ├── App.java
    │   ├── config/AppConfig.java
    │   ├── db/                   Db, SchemaInitializer, SqlErrors
    │   ├── model/                six Java records
    │   ├── dao/                  entity DAOs, DashboardDao, ReportDao
    │   └── web/                  Server, ApiRouter, Forms, Http, Json, ApiException
    ├── main/resources/web/       eight HTML pages, css, js, favicon
    └── test/java/com/vpkbiet/agri/
        ├── *Test.java            JUnit 5 unit tests
        └── *IT.java              JUnit 5 MySQL integration tests
```

## Getting started

### Prerequisites

- JDK 17 or newer
- Maven 3.6+
- MySQL 8 running on `localhost:3306`
- A modern browser

### Database setup

Create a dedicated database and a non-root application account (choose your own password):

```sql
CREATE DATABASE agri_supply_chain
    CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

CREATE USER 'agri_app'@'localhost' IDENTIFIED BY 'YOUR_CHOSEN_PASSWORD';
GRANT ALL PRIVILEGES ON agri_supply_chain.* TO 'agri_app'@'localhost';
FLUSH PRIVILEGES;
```

Alternative: apply the SQL scripts manually:

```bash
mysql -u <user> -p < sql/00_create_database.sql
mysql -u <user> -p agri_supply_chain < sql/01_schema.sql
mysql -u <user> -p agri_supply_chain < sql/02_seed_data.sql
```

### Configuration

No credentials are committed. Environment variables take precedence over local properties; `DB_USER` and `DB_PASSWORD` are required at startup.

```bash
export DB_URL=jdbc:mysql://localhost:3306/agri_supply_chain
export DB_USER=agri_app
export DB_PASSWORD=YOUR_CHOSEN_PASSWORD
export SERVER_HOST=127.0.0.1
export SERVER_PORT=8080
```

For local development, copy `db.properties.example` to `src/main/resources/db.properties` (git-ignored) and fill in the placeholders instead. If your MySQL server uses `caching_sha2_password` over unencrypted local TCP, append `?allowPublicKeyRetrieval=true` to `DB_URL`.

### Maven build

```bash
mvn clean package
```

### Running on Linux / macOS

```bash
java -jar target/agri-supply-chain.jar
# or
./run.sh
```

### Running on Windows

```bat
run.bat
```

Use `build-and-run.bat` to rebuild before starting. On startup, an empty database is created and seeded automatically; existing data is never dropped. If the requested port is busy, the server tries the next port up to 20 attempts and prints the bound address.

### Application URL

Open **http://127.0.0.1:8080** (or the host/port printed by the application). Command-line options: `--port 9090` and `--reset-db --confirm-reset` (destructive, isolated databases only).

## API documentation

All `/api` endpoints return JSON and accept `application/x-www-form-urlencoded` request bodies.

| Method | Path | Purpose |
|---|---|---|
| GET | `/api/health` | Service health check |
| GET | `/api/dashboard` | Dashboard statistics and chart series |
| GET | `/api/options` | Dropdown data including orders without transport |
| GET | `/api/reports` | List of ten available report keys |
| GET | `/api/reports/{key}` | Execute a whitelisted report |
| GET | `/api/{entity}` | List, `?search=`, and `?status=` for orders |
| GET | `/api/{entity}/{id}` | Read one record |
| POST | `/api/{entity}` | Create a record |
| PUT | `/api/{entity}/{id}` | Update a record |
| DELETE | `/api/{entity}/{id}` | Delete a record |

`{entity}` is one of `farmers`, `crops`, `buyers`, `production`, `orders`, `transport`.

Full request fields, example payloads, response shapes and status codes: [API documentation](docs/API.md).

## Testing

Unit tests (`*Test.java`) run without a database via `mvn test`. Integration tests (`*IT.java`) run against an isolated MySQL database via `mvn verify` when `IT_DB_URL`, `IT_DB_USER` and `IT_DB_PASSWORD` are set; otherwise Failsafe skips them.

Verified local results on an isolated MySQL 8 instance: **23 unit tests and 16 integration tests passed, 0 failed, 0 skipped**. The [Java CI](https://github.com/Vedant2426/agri-supply-chain/actions/workflows/ci.yml) GitHub Actions workflow runs both suites on an isolated MySQL 8.4 service container for pushes and pull requests to `main`. See [Testing documentation](docs/TESTING.md) for commands, isolation guards, CI details and the verified local environment.

```bash
mvn clean test
mvn clean verify   # with IT_DB_* configured
```

## Screenshots

| Page | Screenshot |
|---|---|
| Dashboard | [dashboard](docs/screenshots/dashboard.png) |
| Farmers | [farmers](docs/screenshots/farmers.png) |
| Orders | [orders](docs/screenshots/orders.png) |
| Reports | [reports](docs/screenshots/reports.png) |
| Full Order Detail report | [report-order-detail](docs/screenshots/report-order-detail.png) |

All nine 1440 px captures are in the [screenshot gallery](docs/screenshots/).

## Limitations

- Local demonstration application; no public deployment or continuous deployment is configured (CI runs automated tests only).
- No authentication, authorization or CSRF protection — the HTTP server binds to `127.0.0.1` by default and must not be exposed publicly.
- Single-user, single-threaded per request with a fixed small connection pool; not intended for high concurrency.
- Destructive reset safeguards: `01_schema.sql` and `02_seed_data.sql` are non-destructive; dropping tables requires `sql/99_reset_database.sql` or `--reset-db --confirm-reset` against an isolated development database.

## Future improvements

- Add authentication and role-based access before any network deployment.
- Expand automated integration coverage to full browser-level UI flows.
- Add optional Docker Compose setup for reproducible local MySQL provisioning.

## Author

**Vedant Awachar**

- GitHub: https://github.com/Vedant2426
- Portfolio: https://vedantawachar.vercel.app
- LinkedIn: https://www.linkedin.com/in/vedant-awachar-b708b632a/
