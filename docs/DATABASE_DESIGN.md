# Database Design

The schema has six InnoDB tables in third normal form, created by `sql/01_schema.sql` and populated with synthetic demonstration data by `sql/02_seed_data.sql`. All six entities, their primary keys, foreign keys and cardinalities follow the project's ER model.

## Complete ER diagram

```mermaid
erDiagram
    direction LR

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

    BUYER {
        int Buyer_ID PK
        string Buyer_Name
        string Phone
        string Address
    }

    PRODUCTION {
        int Production_ID PK
        int Farmer_ID FK
        int Crop_ID FK
        decimal Quantity
        date Production_Date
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

    FARMER ||--o{ PRODUCTION : "PRODUCES"
    CROP   ||--o{ PRODUCTION : "IS_USED_IN"
    BUYER  ||--o{ ORDERS     : "PLACES"
    FARMER ||--o{ ORDERS     : "FULFILLS"
    CROP   ||--o{ ORDERS     : "IS_ORDERED_IN"
    ORDERS ||--o| TRANSPORT  : "HAS_DELIVERY"
```

`ORDER` is a reserved word in MySQL, so the table is named **`orders`** and always quoted with back-quotes in SQL. Entity, column and relationship names are otherwise preserved.

## Schema explanation

| ER entity | Table | Columns | Role |
|---|---|---|---|
| FARMER | `farmer` | `Farmer_ID`, `Name`, `Phone`, `Address`, `Village` | Master data for producers |
| CROP | `crop` | `Crop_ID`, `Crop_Name`, `Category`, `Season` | Master crop catalogue |
| BUYER | `buyer` | `Buyer_ID`, `Buyer_Name`, `Phone`, `Address` | Master data for purchasers |
| PRODUCTION | `production` | `Production_ID`, `Farmer_ID`, `Crop_ID`, `Quantity`, `Production_Date` | Records how much of a crop a farmer produced |
| ORDER | `orders` | `Order_ID`, `Buyer_ID`, `Farmer_ID`, `Crop_ID`, `Quantity`, `Order_Date`, `Status` | Buyer order assigned to a farmer and crop |
| TRANSPORT | `transport` | `Transport_ID`, `Order_ID`, `Vehicle_No`, `Driver_Name`, `Source`, `Destination`, `Transport_Date`, `Delivery_Status` | Delivery details for an order |

Abstract ER type labels map to concrete MySQL types:

| ER label | MySQL type |
|---|---|
| `int` (primary keys) | `INT NOT NULL AUTO_INCREMENT` |
| `int` (foreign keys) | `INT NOT NULL` |
| `string` | `VARCHAR(n)` sized per column (`20`–`255`) |
| `decimal` | `DECIMAL(10,2)` |
| `date` | `DATE` |

All tables use `ENGINE = InnoDB` and `DEFAULT CHARSET = utf8mb4`.

## Table relationships

| Relationship | Cardinality | Foreign key | On update | On delete |
|---|---|---|---|---|
| FARMER – PRODUCTION | 1:M | `production.Farmer_ID -> farmer.Farmer_ID` | CASCADE | RESTRICT |
| CROP – PRODUCTION | 1:M | `production.Crop_ID -> crop.Crop_ID` | CASCADE | RESTRICT |
| BUYER – ORDERS | 1:M | `orders.Buyer_ID -> buyer.Buyer_ID` | CASCADE | RESTRICT |
| FARMER – ORDERS (FULFILLS) | 1:M | `orders.Farmer_ID -> farmer.Farmer_ID` | CASCADE | RESTRICT |
| CROP – ORDERS | 1:M | `orders.Crop_ID -> crop.Crop_ID` | CASCADE | RESTRICT |
| ORDERS – TRANSPORT | 1:0..1 | `transport.Order_ID -> orders.Order_ID` | CASCADE | CASCADE |

`orders.Farmer_ID` records which farmer fulfils the order, so FULFILLS is 1:M.

### Unique transport assignment

`transport.Order_ID` is both a foreign key and `UNIQUE` (`uq_transport_order`). A foreign key alone would allow many deliveries for one order; the unique constraint makes the relationship one-to-one (an order has zero or one delivery). The application checks for an existing delivery first and returns `409 Conflict`, while `UNIQUE` is the database-level guarantee for any writer. `ON DELETE CASCADE` is used only here because a delivery has no meaning without its order; `ON DELETE RESTRICT` protects all master-data references.

## Constraints

```sql
-- Primary keys: surrogate AUTO_INCREMENT integers on all six tables

-- Unique constraints
CONSTRAINT uq_crop_name       UNIQUE (Crop_Name)
CONSTRAINT uq_transport_order UNIQUE (Order_ID)

-- Referential integrity: six declared foreign keys (table above)

-- Domain integrity (CHECK constraints)
CHECK (Quantity > 0)                          -- production and orders
CHECK (Status IN ('Pending','Confirmed','Shipped','Delivered','Cancelled'))
CHECK (Delivery_Status IN ('Pending','In Transit','Delivered','Failed'))
CHECK (REGEXP_LIKE(Phone, '^[+]?[0-9][0-9 -]*$')
       AND CHAR_LENGTH(REGEXP_REPLACE(Phone, '[^0-9]', '')) BETWEEN 10 AND 15)
                                              -- farmer and buyer
```

Phone rules (optional leading `+`, digits, spaces and hyphens, 10–15 actual digits) are applied identically in `Forms.phone` and in both database `CHECK` constraints so punctuation cannot bypass the length requirement. Status whitelists are also checked in `ApiRouter` for readable error messages, with the database `CHECK` as the final guarantee. `Quantity` is positive `DECIMAL(10,2)` (maximum `99999999.99`, at most two decimal places).

## Indexes

Primary keys and `UNIQUE` constraints are indexed automatically by InnoDB. Secondary indexes mirror the application's actual joins and filters:

| Index | Table | Purpose |
|---|---|---|
| `idx_prod_farmer`, `idx_prod_crop` | `production` | joins to farmer and crop |
| `idx_prod_date` | `production` | date-based ordering |
| `idx_order_buyer`, `idx_order_farmer`, `idx_order_crop` | `orders` | the three foreign-key joins |
| `idx_order_date` | `orders` | recent-orders ordering |
| `idx_order_status` | `orders` | status filter |

Search predicates use a leading wildcard (`LIKE '%Patil%'`), which cannot use a B-tree index. That is acceptable at this data size; a full-text index would be the next step for larger datasets.

## Normalization rationale

- **1NF:** every column holds a single atomic value. There are no repeating groups or comma-separated lists; a farmer's multiple crops are multiple `production` rows.
- **2NF:** every table has a single-column surrogate primary key, so no attribute can depend on part of a composite key.
- **3NF:** non-key attributes depend only on the key, the whole key and nothing but the key. Farmer, crop and buyer details each live in one master table; `production` and `orders` hold only foreign keys, so a buyer's address cannot drift between orders. Copying `Buyer_Name` into every order row would create update anomalies — the foreign key removes them.

Single-row writes rely on InnoDB statement atomicity. `Db.release` resets `autoCommit = true` when a connection returns to the pool so no half-open transaction leaks between requests.

## Sample analytical queries

The application's ten report queries are in `sql/03_reports_queries.sql` and exposed via `GET /api/reports` (see [API documentation](API.md)). Selected examples:

**Orders waiting for transport (R7)** — uses the 1:0..1 rule directly:

```sql
SELECT o.Order_ID                   AS Order_ID,
       b.Buyer_Name                 AS Buyer,
       f.Name                       AS Farmer,
       c.Crop_Name                  AS Crop,
       o.Quantity                   AS Quantity,
       o.Order_Date                 AS Order_Date,
       o.Status                     AS Status
  FROM `orders` o
  JOIN buyer  b ON b.Buyer_ID  = o.Buyer_ID
  JOIN farmer f ON f.Farmer_ID = o.Farmer_ID
  JOIN crop   c ON c.Crop_ID   = o.Crop_ID
 WHERE o.Order_ID NOT IN (SELECT Order_ID FROM transport)
 ORDER BY o.Order_Date;
```

**Crop demand vs production (R9)** — aggregates each child table *before* joining to avoid multiplying rows across two independent 1:M relationships:

```sql
SELECT c.Crop_Name AS Crop,
       COALESCE(p.Produced, 0) AS Produced,
       COALESCE(o.Ordered, 0)  AS Ordered,
       ROUND(COALESCE(o.Ordered, 0) - COALESCE(p.Produced, 0), 2) AS Difference
  FROM crop c
  LEFT JOIN (SELECT Crop_ID, SUM(Quantity) AS Produced
               FROM production GROUP BY Crop_ID) p ON p.Crop_ID = c.Crop_ID
  LEFT JOIN (SELECT Crop_ID, SUM(Quantity) AS Ordered
               FROM `orders` GROUP BY Crop_ID) o ON o.Crop_ID = c.Crop_ID
 ORDER BY Ordered DESC, Produced DESC;
```

Joining `production` and `orders` directly would produce a cartesian product per crop and inflate both totals.

**Full order detail (R10)** — joins all six tables in one query:

```sql
SELECT o.Order_ID       AS Order_ID,
       b.Buyer_Name     AS Buyer,
       f.Name           AS Farmer,
       f.Village        AS Village,
       c.Crop_Name      AS Crop,
       o.Quantity       AS Quantity,
       o.Order_Date     AS Order_Date,
       o.Status         AS Status,
       t.Vehicle_No     AS Vehicle,
       t.Delivery_Status AS Delivery
  FROM `orders` o
  JOIN buyer  b ON b.Buyer_ID  = o.Buyer_ID
  JOIN farmer f ON f.Farmer_ID = o.Farmer_ID
  JOIN crop   c ON c.Crop_ID   = o.Crop_ID
  LEFT JOIN transport t ON t.Order_ID = o.Order_ID
 ORDER BY o.Order_Date DESC, o.Order_ID DESC;
```

`sql/03_reports_queries.sql` also defines the `v_order_summary` view and integrity check queries (all expected to return 0).

## Sample data volume

`sql/02_seed_data.sql` inserts 147 synthetic rows: 20 farmers, 15 crops, 40 production records, 12 buyers, 35 orders and 25 transport records. All names, phone numbers and vehicle numbers are fictional. Only `Shipped` and `Delivered` orders have transport records, demonstrating both sides of the 1:0..1 relationship. Running the seed script twice on a populated database is rejected by primary keys rather than deleting rows.
