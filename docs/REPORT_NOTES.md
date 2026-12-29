# How this project maps to the report

The report is *Mini Project Report DBMS RAW.docx*. This note lists what is now
implemented, section by section, so the document can be completed accurately.

---

## Section 3 — Database Design

The report's tables match the implemented schema column for column, including
data types, PK/FK markers and the `FK, UNIQUE` marker on `transport.Order_ID`.

Only the type labels were made concrete, as the report itself recommends in
section 3.7:

| Report label | Implemented type |
|---|---|
| `string` | `VARCHAR(n)` with a length per column |
| `decimal` | `DECIMAL(10,2)` |
| `date` | `DATE` |
| `int` | `INT AUTO_INCREMENT` for primary keys |

One naming change is unavoidable: the entity `ORDER` is a MySQL reserved word, so
the table is `orders` (always back-quoted). Worth a one-line footnote in section 3.

Full DDL: `sql/01_schema.sql`.

---

## Section 4 — ER Diagram and Relationships

The diagram is unchanged. A Mermaid version that renders in Markdown is in
[Database design](DATABASE_DESIGN.md). The relationship table in section 4.1
matches the constraints actually created:

| Report relationship | Implemented as |
|---|---|
| Farmer – Production | `fk_prod_farmer`, 1:M |
| Crop – Production | `fk_prod_crop`, 1:M |
| Farmer – Order | `fk_order_farmer`, 1:M |
| Crop – Order | `fk_order_crop`, 1:M |
| Buyer – Order | `fk_order_buyer`, 1:M |
| Order – Transport | `uq_transport_order` UNIQUE + `fk_trans_order`, 1:1 |

Section 4.2 ends with a note to "verify the intended business rule for the
Farmer–Order relationship". That rule is now settled: `orders.Farmer_ID` records
which farmer has to fulfil the order, i.e. FULFILLS is 1:M.

---

## Section 5 — Technical Specifications

The proposed stack in section 5.2 is what was used, with two clarifications:

- **Front End** — HTML, CSS and JavaScript, no framework and no CDN, so the app
  works offline during a demo.
- **Back End** — Java with JDBC as proposed. The HTTP server is the JDK's built-in
  `com.sun.net.httpserver`, so no Tomcat installation is required. The only
  external library is the MySQL Connector/J driver.

That last point is worth stating explicitly, because it means the whole project is
one `java -jar` command.

---

## Section 6 — Output Screens

The report currently has proposed captions and the instruction *"Insert actual
screenshots below these captions when the application is available."* The
application is now available and the screens have been captured:

| Report caption | Screenshot |
|---|---|
| Dashboard | `docs/screenshots/dashboard.png` |
| Farmer Management | `docs/screenshots/farmers.png` |
| Crop Management | `docs/screenshots/crops.png` |
| Production Entry | `docs/screenshots/production.png` |
| Buyer Management | `docs/screenshots/buyers.png` |
| Order Management | `docs/screenshots/orders.png` |
| Transport Management | `docs/screenshots/transport.png` |
| Reports | `docs/screenshots/reports.png` |

An extra capture of the "Full Order Detail" report is in
`docs/screenshots/report-order-detail.png` if a multi-table join result is wanted.

To regenerate any screenshot: run the app, open the page at
`http://localhost:8080`, and capture the browser window.

---

## Section 7 — User Manual / Workflow

The seven-step workflow in the report works exactly as written:

1. **Maintain farmer details** — Farmers screen, *Add farmer*.
2. **Maintain crop details** — Crops screen, *Add crop*.
3. **Record production** — Production screen; farmer and crop come from dropdowns.
4. **Maintain buyer details** — Buyers screen.
5. **Create an order** — Orders screen; buyer, farmer and crop from dropdowns.
6. **Record transportation** — Transport screen; only orders without a delivery
   are offered, and a second record for the same order is refused.
7. **Search and review records** — search boxes on every list, the status filter on
   Orders, and the ten queries on the Reports screen.

Step 6 of the report says the unique `Order_ID` rule "prevents more than one
transport record for the same order". This is implemented twice: the application
checks it first and returns a clear message, and the `UNIQUE` constraint enforces
it at the database level.

---

## Section 8 — Conclusion

The report says the next stage is to "implement the schema in MySQL, develop the
web forms and validate the relationships with sample data." That is done:

- schema created in MySQL 8.0;
- all seven screens built and working;
- 147 sample rows loaded, with the 1:1 and 1:M relationships exercised;
- every endpoint and every screen tested.

The future enhancements listed in section 8 remain unimplemented, correctly —
they are not in the ER diagram.

---

## Section 9 — Bibliography

No change needed. The project follows the SQL taught in Elmasri & Navathe and
Silberschatz et al., and the MySQL 8.0 reference manual.

---

## Verifying the claims

```bash
# referential integrity: each query should return 0
mysql -u <user> -p agri_supply_chain < sql/03_reports_queries.sql

# run the app and try the rules by hand
java -jar target/agri-supply-chain.jar
```

Three checks that are quick to demonstrate:

1. Try to delete a farmer who has production records → refused by
   `ON DELETE RESTRICT`.
2. Try to add a second transport record for the same order → refused by the
   application and by `UNIQUE(Order_ID)`.
3. Try to save a crop named `Onion` twice → refused by `UNIQUE(Crop_Name)`.
