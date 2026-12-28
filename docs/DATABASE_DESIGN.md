# Database Design Notes

## 1. From the ER diagram to tables

Each entity in the diagram becomes one table, and each attribute becomes one
column with a matching name.

| ER entity | Table | Primary key |
|---|---|---|
| FARMER | `farmer` | `Farmer_ID` |
| CROP | `crop` | `Crop_ID` |
| PRODUCTION | `production` | `Production_ID` |
| BUYER | `buyer` | `Buyer_ID` |
| ORDER | `orders` | `Order_ID` |
| TRANSPORT | `transport` | `Transport_ID` |

The `string` labels on the diagram are mapped to `VARCHAR(n)` with a length that
fits the data; `decimal` becomes `DECIMAL(10,2)`, which stores weights to two
decimal places. `date` becomes `DATE`.

## 2. Normalisation

The schema is in **third normal form**.

**First normal form.** Every column holds a single atomic value. There are no
repeating groups and no comma-separated lists. A farmer's two crops are two rows
in `production`, not two columns in `farmer`.

**Second normal form.** Every table has a single-column surrogate primary key
(`..._ID`), so there can be no partial dependency on part of a composite key.
Attributes such as `Name`, `Village` and `Phone` depend on the whole key.

**Third normal form.** No non-key column determines another non-key column.
Buyer details live only in `buyer`, crop details only in `crop`, and farmer
details only in `farmer`. `production` and `orders` store just the foreign keys,
so a buyer's address is written once and cannot drift between orders.

If `Buyer_Name` were copied into every order row, changing a buyer's name would
mean updating many rows and risking inconsistency. The foreign key removes that
problem — which is exactly the anomaly 3NF is designed to prevent.

## 3. Keys

**Primary keys** are surrogate integers with `AUTO_INCREMENT`. They are stable
even if a name changes, they are compact for indexing, and they make the
foreign-key columns small.

**Foreign keys** are declared, not merely implied:

| Child column | References | On update | On delete |
|---|---|---|---|
| `production.Farmer_ID` | `farmer.Farmer_ID` | CASCADE | RESTRICT |
| `production.Crop_ID` | `crop.Crop_ID` | CASCADE | RESTRICT |
| `orders.Buyer_ID` | `buyer.Buyer_ID` | CASCADE | RESTRICT |
| `orders.Farmer_ID` | `farmer.Farmer_ID` | CASCADE | RESTRICT |
| `orders.Crop_ID` | `crop.Crop_ID` | CASCADE | RESTRICT |
| `transport.Order_ID` | `orders.Order_ID` | CASCADE | **CASCADE** |

`RESTRICT` protects master data: a farmer who has production records or orders
cannot be deleted, so historical records never point at nothing. `CASCADE` on
`transport.Order_ID` is the one exception, because a delivery record is owned by
its order.

A **UNIQUE** constraint is placed on:

- `crop.Crop_Name` — two crops cannot share a name;
- `transport.Order_ID` — this is what makes ORDER–TRANSPORT one-to-one.

## 4. Domain integrity (CHECK constraints)

```sql
CHECK (Quantity > 0)                          -- production and orders
CHECK (Status IN ('Pending','Confirmed','Shipped','Delivered','Cancelled'))
CHECK (Delivery_Status IN ('Pending','In Transit','Delivered','Failed'))
CHECK (REGEXP_LIKE(Phone, '^[+]?[0-9][0-9 -]*$')
       AND CHAR_LENGTH(REGEXP_REPLACE(Phone, '[^0-9]', '')) BETWEEN 10 AND 15)
                                              -- farmer and buyer
```

Phone rules (digits, spaces, hyphens, optional leading '+', 10–15 actual digits)
are enforced identically in `Forms.phone` and in the database `CHECK` constraints,
so punctuation cannot be used to bypass the minimum length.

The status lists are duplicated in `ApiRouter` so a bad value is rejected with a
readable message before it ever reaches MySQL; the `CHECK` constraint is the
guarantee in case anything writes directly to the database.

## 5. Indexes

Primary keys and the UNIQUE constraints are indexed automatically. Additional
indexes support the queries the application actually runs:

| Index | Table | Why |
|---|---|---|
| `idx_prod_farmer`, `idx_prod_crop` | production | joins to farmer and crop |
| `idx_prod_date` | production | ordering by date |
| `idx_order_buyer`, `idx_order_farmer`, `idx_order_crop` | orders | the three joins |
| `idx_order_date` | orders | "recent orders" ordering |
| `idx_order_status` | orders | the status filter |

A search such as `f.Name LIKE '%Patil%'` cannot use an index because of the
leading wildcard. That is acceptable at this data size; a production system would
use a full-text index.

## 6. The one query that needs care

"Crop Demand vs Production" joins two one-to-many relationships to the same
parent. Joining `production` and `orders` directly would produce a cartesian
product — each production row pairing with each order row — and every total would
be inflated.

The report therefore aggregates each child table first and only then joins:

```sql
LEFT JOIN (SELECT Crop_ID, SUM(Quantity) AS Produced
             FROM production GROUP BY Crop_ID) p ON p.Crop_ID = c.Crop_ID
LEFT JOIN (SELECT Crop_ID, SUM(Quantity) AS Ordered
             FROM `orders` GROUP BY Crop_ID) o ON o.Crop_ID = c.Crop_ID
```

This is worth pointing out in a viva: it is the difference between a correct
report and one that silently multiplies its own numbers.

## 7. Transactions

Single-row inserts and updates rely on InnoDB's per-statement atomicity. Where a
change touches more than one row the DAO code could wrap it in an explicit
transaction; the connection pool resets `autoCommit` to `true` when a connection
is returned, so no half-open transaction can leak into the next request.

## 8. Data volume in the sample set

| Table | Rows |
|---|---|
| farmer | 20 |
| crop | 15 |
| production | 40 |
| buyer | 12 |
| orders | 35 |
| transport | 25 |

The data is realistic for the Baramati / Pune region: sugarcane, onion, soybean,
cotton, tur, jowar, grapes and pomegranate, with buyers such as market yards and
food-processing units. Only orders that are `Shipped` or `Delivered` have a
transport record, so the set demonstrates both sides of the 1:1 relationship.
