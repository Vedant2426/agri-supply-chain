# Entity Relationship Diagram

Rendered by any Mermaid-aware viewer (GitHub, VS Code with the Markdown Preview
Mermaid extension, or <https://mermaid.live>).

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
        string Crop_Name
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
        int Order_ID FK "UNIQUE"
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

## Cardinality summary

| Relationship | Left | Right | Meaning |
|---|---|---|---|
| PRODUCES | FARMER (1) | PRODUCTION (M) | One farmer can have many production records; each production record belongs to exactly one farmer |
| IS_USED_IN | CROP (1) | PRODUCTION (M) | One crop appears in many production records; each production record is for one crop |
| PLACES | BUYER (1) | ORDERS (M) | One buyer places many orders; each order belongs to one buyer |
| FULFILLS | FARMER (1) | ORDERS (M) | One farmer serves many orders; each order names one farmer |
| IS_ORDERED_IN | CROP (1) | ORDERS (M) | One crop appears in many orders; each order is for one crop |
| HAS_DELIVERY | ORDERS (1) | TRANSPORT (1) | An order has **at most one** transport record — enforced by `UNIQUE(Order_ID)` |

## Why the ORDER–TRANSPORT side is 1:1

The ER diagram marks `Order_ID` in `TRANSPORT` as **FK, UNIQUE**. A foreign key
alone would allow many transport rows per order; the `UNIQUE` constraint is what
turns the relationship into one-to-one. The schema therefore declares:

```sql
CONSTRAINT uq_transport_order UNIQUE (Order_ID),
CONSTRAINT fk_trans_order FOREIGN KEY (Order_ID)
    REFERENCES `orders` (Order_ID) ON DELETE CASCADE
```

`ON DELETE CASCADE` is used here because a delivery record has no meaning without
its order. Everywhere else `ON DELETE RESTRICT` is used so that master data
cannot disappear while transactions still reference it.

## Design note on `ORDER`

`ORDER` is a reserved SQL keyword. The table is therefore named **`orders`** and
must be quoted with back-quotes in every statement:

```sql
SELECT * FROM `orders`;
```

The ER diagram's entity name, the column names and the attribute names are all
otherwise preserved exactly.
