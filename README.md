# Agriculture Supply Chain Management System

**Direct Farmer to Consumer** — a DBMS mini project for
Vidya Pratishthan's Kamalnayan Bajaj Institute of Engineering and Technology, Baramati.

The project is built directly from the ER diagram in the report: six entities,
their primary keys, their foreign keys, and the cardinalities shown on the diagram.

---

## 1. What this project is

A working web application backed by MySQL. It stores farmers, crops, production
records, buyers, orders and transport details, and lets you add, edit, search and
delete every kind of record. A Reports screen runs ten aggregate SQL queries
against the same tables.

It is deliberately built with **plain JDBC and no ORM and no framework**, so every
SQL statement is visible in the DAO classes — which is the point of a DBMS project.

| Layer | Technology |
|---|---|
| Database | MySQL 8.0 (InnoDB, `utf8mb4`) |
| Back end | Java 17+ with JDBC (`PreparedStatement` only) |
| HTTP server | JDK built-in `com.sun.net.httpserver` (no Tomcat needed) |
| Front end | HTML, CSS, JavaScript — no framework, no CDN |
| Build | Maven, output is one runnable jar |

---

## 2. Requirements

- **JDK 17 or newer** (tested on JDK 26)
- **Maven 3.6+**
- **MySQL 8.0** running as a service on port `3306`
- A modern browser

---

## 3. Database setup

The database is called `agri_supply_chain`.

### Option A — let the application do it (recommended)

The application creates and seeds the schema automatically the first time it
starts against an empty database. Create the database and the application user
once:

```sql
CREATE DATABASE agri_supply_chain
    CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

CREATE USER 'agri_app'@'localhost' IDENTIFIED BY 'YOUR_CHOSEN_PASSWORD';
GRANT ALL PRIVILEGES ON agri_supply_chain.* TO 'agri_app'@'localhost';
FLUSH PRIVILEGES;
```

Then run the jar with `DB_USER=agri_app` and `DB_PASSWORD` set to your chosen
password (section 4) — tables and sample data are created automatically when
the database is empty. Normal startup never drops or truncates existing data.

### Option B — run the SQL scripts by hand

```bash
mysql -u <user> -p < sql/00_create_database.sql
mysql -u <user> -p agri_supply_chain < sql/01_schema.sql
mysql -u <user> -p agri_supply_chain < sql/02_seed_data.sql
```

The schema and seed scripts use whichever database you select on the command
line, so they also work with a separate isolated development database.

### Reset an isolated development database

```bash
java -jar target/agri-supply-chain.jar --reset-db --confirm-reset
```

This drops the tables, recreates them and reloads the sample data. Both flags
are required; never run this against an existing user database.

---

## 4. Build and run

```bash
# build the runnable jar
mvn package

# run it
java -jar target/agri-supply-chain.jar
```

On Linux/macOS run `./run.sh`; on Windows double-click **`run.bat`**.

Then open **<http://localhost:8080>**.

If port 8080 is busy, the application automatically tries 8081, 8082 and so on,
and prints the port it actually used.

### Command line options

| Option | Effect |
|---|---|
| `--reset-db --confirm-reset` | Explicit opt-in: drop, recreate and re-seed an isolated development database |
| `--port 9090` | Start on a specific port |

---

## 5. Connection settings

No credentials are committed. Set environment variables (preferred):

```bash
export DB_URL=jdbc:mysql://localhost:3306/agri_supply_chain
export DB_USER=agri_app
export DB_PASSWORD=YOUR_CHOSEN_PASSWORD
export SERVER_HOST=127.0.0.1   # localhost by default
export SERVER_PORT=8080
```

Or copy `db.properties.example` to `src/main/resources/db.properties` (git-ignored)
and fill in the placeholders. Environment variables take precedence, and
`DB_USER` / `DB_PASSWORD` are required at startup. Run the application with a
dedicated non-root MySQL account that has rights only on `agri_supply_chain`.
Use TLS-enabled connections for anything beyond local development.

---

## 6. The schema

Six tables, exactly as drawn in the ER diagram.

### `farmer`

| Column | Type | Key |
|---|---|---|
| Farmer_ID | INT AUTO_INCREMENT | **PK** |
| Name | VARCHAR(100) | |
| Phone | VARCHAR(20) | |
| Address | VARCHAR(255) | |
| Village | VARCHAR(100) | |

### `crop`

| Column | Type | Key |
|---|---|---|
| Crop_ID | INT AUTO_INCREMENT | **PK** |
| Crop_Name | VARCHAR(100) | UNIQUE |
| Category | VARCHAR(50) | |
| Season | VARCHAR(50) | |

### `production`

| Column | Type | Key |
|---|---|---|
| Production_ID | INT AUTO_INCREMENT | **PK** |
| Farmer_ID | INT | **FK → farmer** |
| Crop_ID | INT | **FK → crop** |
| Quantity | DECIMAL(10,2) | CHECK > 0 |
| Production_Date | DATE | |

### `buyer`

| Column | Type | Key |
|---|---|---|
| Buyer_ID | INT AUTO_INCREMENT | **PK** |
| Buyer_Name | VARCHAR(100) | |
| Phone | VARCHAR(20) | |
| Address | VARCHAR(255) | |

### `orders`

| Column | Type | Key |
|---|---|---|
| Order_ID | INT AUTO_INCREMENT | **PK** |
| Buyer_ID | INT | **FK → buyer** |
| Quantity | DECIMAL(10,2) | CHECK > 0 |
| Farmer_ID | INT | **FK → farmer** |
| Order_Date | DATE | |
| Status | VARCHAR(20) | CHECK in list |
| Crop_ID | INT | **FK → crop** |

> `ORDER` is a reserved word in MySQL, so the table is named `orders` and is
> always written with back-quotes.

### `transport`

| Column | Type | Key |
|---|---|---|
| Transport_ID | INT AUTO_INCREMENT | **PK** |
| Order_ID | INT | **FK → orders**, **UNIQUE** |
| Vehicle_No | VARCHAR(30) | |
| Driver_Name | VARCHAR(100) | |
| Source | VARCHAR(255) | |
| Destination | VARCHAR(255) | |
| Transport_Date | DATE | |
| Delivery_Status | VARCHAR(20) | CHECK in list |

### Relationships

| Relationship | Cardinality | Enforced by |
|---|---|---|
| FARMER – PRODUCTION (PRODUCES) | 1 : M | `production.Farmer_ID` FK |
| CROP – PRODUCTION (IS_USED_IN) | 1 : M | `production.Crop_ID` FK |
| BUYER – ORDERS (PLACES) | 1 : M | `orders.Buyer_ID` FK |
| FARMER – ORDERS (FULFILLS) | 1 : M | `orders.Farmer_ID` FK |
| CROP – ORDERS (IS_ORDERED_IN) | 1 : M | `orders.Crop_ID` FK |
| ORDERS – TRANSPORT | 1 : 1 | `transport.Order_ID` FK **+ UNIQUE** |

Referential actions: `ON UPDATE CASCADE`, `ON DELETE RESTRICT` everywhere except
`transport → orders`, which uses `ON DELETE CASCADE` so deleting an order also
removes its single delivery record.

---

## 7. Screens

| Page | What it does |
|---|---|
| **Dashboard** (`/`) | Counts, crop-wise production chart, order pipeline, recent orders |
| **Farmers** | Add, edit, delete, search by name / village / phone / address |
| **Crops** | Crop catalogue with category and season |
| **Buyers** | Buyer contact records |
| **Production** | Which farmer produced how much of which crop, and when |
| **Orders** | Buyer + farmer + crop + quantity + date + status, filterable by status |
| **Transport** | Vehicle, driver and route for an order; only orders without a delivery are offered |
| **Reports** | Ten aggregate queries with CSV export |

Screenshots of every page are in [`docs/screenshots`](docs/screenshots).

---

## 8. HTTP API

All endpoints return JSON and accept
`application/x-www-form-urlencoded` request bodies.

| Method | Path | Purpose |
|---|---|---|
| GET | `/api/health` | Service check |
| GET | `/api/dashboard` | Dashboard statistics |
| GET | `/api/options` | Dropdown data (farmers, crops, buyers, free orders) |
| GET | `/api/reports` | List of available reports |
| GET | `/api/reports/{key}` | Run one report |
| GET | `/api/{entity}` | List / search (`?search=`), orders also takes `?status=` |
| GET | `/api/{entity}/{id}` | Read one record |
| POST | `/api/{entity}` | Create |
| PUT | `/api/{entity}/{id}` | Update |
| DELETE | `/api/{entity}/{id}` | Delete |

`{entity}` is one of `farmers`, `crops`, `buyers`, `production`, `orders`,
`transport`.

Errors use the right status code and a readable message:

```json
{ "error": "Order #1 already has a transport record. An order can have only one delivery (1:1 relationship).", "success": false }
```

| Status | Meaning |
|---|---|
| 400 | Validation failed or a related record does not exist |
| 404 | Record or endpoint not found |
| 405 | Wrong HTTP method for that endpoint |
| 409 | Duplicate value, or delete blocked by a foreign key |
| 500 | Unexpected server error |

---

## 9. Project structure

```
AgricultureSupplyChain/
├── pom.xml
├── run.sh                        Linux/macOS launcher
├── run.bat                       start without rebuilding
├── build-and-run.bat             rebuild then start
├── db.properties.example         local configuration template (no secrets)
├── .env.example                  environment variable template
├── sql/
│   ├── 00_create_database.sql    optional default database creation (CLI only)
│   ├── 01_schema.sql             non-destructive six-table schema + constraints
│   ├── 02_seed_data.sql          20 farmers, 15 crops, 40 production,
│   │                             12 buyers, 35 orders, 25 transports
│   ├── 03_reports_queries.sql    report queries + integrity checks + view
│   └── 99_reset_database.sql     explicit opt-in destructive reset
├── docs/
│   ├── ERD.md                    Mermaid ER diagram
│   ├── DATABASE_DESIGN.md        design notes, normalisation, integrity
│   ├── REPORT_NOTES.md           how this maps to the project report
│   └── screenshots/              captured screens of the running app
└── src/main/
    ├── java/com/vpkbiet/agri/
    │   ├── App.java              entry point
    │   ├── config/AppConfig.java settings and JDBC URL
    │   ├── db/
    │   │   ├── Db.java           small connection pool
    │   │   ├── SchemaInitializer.java  runs the SQL scripts on first run
    │   │   └── SqlErrors.java    friendly messages for MySQL error codes
    │   ├── model/                six records, one per table
    │   ├── dao/                  one DAO per table + reports + dashboard
    │   └── web/
    │       ├── Server.java       HTTP server and static files
    │       ├── ApiRouter.java    routing and business rules
    │       ├── Forms.java        server-side validation
    │       ├── Json.java         minimal JSON writer
    │       ├── Http.java         request / response helpers
    │       └── ApiException.java
    └── resources/
        └── web/                  index.html + 7 pages, css, js, favicon
```

---

## 10. Things worth showing in a viva

1. **The 1:1 relationship is real.** Try adding a second transport record for an
   order: the application returns a clear conflict message, and the `UNIQUE`
   constraint on `transport.Order_ID` guarantees it even if the check is bypassed.
2. **Foreign keys protect the data.** Deleting a farmer who has production
   records is refused by MySQL with `ON DELETE RESTRICT`.
3. **`CHECK` constraints work.** Quantity must be positive, and `Status` /
   `Delivery_Status` can only hold the allowed values.
4. **No SQL injection.** Every query uses `PreparedStatement` with bound
   parameters — including the search boxes.
5. **Aggregates without fan-out.** The "Crop Demand vs Production" report sums
   each child table *before* joining, so `production` and `orders` rows do not
   multiply each other.

---

## 11. Out of scope

Following section 2.2 of the report, these are deliberately **not** implemented:
payment processing, price management, inventory valuation, user login /
role-based access, notifications and analytics beyond the ten reports. They are
listed as future enhancements.
