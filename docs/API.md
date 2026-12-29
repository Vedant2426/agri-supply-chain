# API Documentation

The application exposes a JSON API under `/api` plus static frontend files served from the JAR. All responses use `application/json; charset=utf-8`. Request bodies for `POST` and `PUT` use `application/x-www-form-urlencoded` (UTF-8), matching the vanilla-JS frontend; JSON request bodies are not parsed. The server binds to `127.0.0.1:8080` by default.

## Conventions

- Entity paths are `/api/farmers`, `/api/crops`, `/api/production`, `/api/buyers`, `/api/orders` and `/api/transport`.
- `{id}` is a positive integer. Non-numeric or non-positive IDs return `400`.
- Query parameters: `search` (all six entity lists), `status` (orders only; one of `Pending`, `Confirmed`, `Shipped`, `Delivered`, `Cancelled`).
- `POST`/`PUT` form fields are required unless noted. Text is trimmed and length-limited; quantities are positive `DECIMAL(10,2)` (max `99999999.99`, at most two significant decimal places); dates are ISO `yyyy-MM-dd`; phone numbers contain 10–15 digits plus optional spaces, hyphens and a leading `+`.
- Production and order dates may not be more than one day in the future.
- A transport record can be created only for an order that has none (`409 Conflict` otherwise).

## Endpoint overview

| Method | Path | Description |
|---|---|---|
| GET | `/api/health` | Health check |
| GET | `/api/dashboard` | Dashboard counts, totals, status breakdowns and recent orders |
| GET | `/api/options` | Dropdown option lists and status choices |
| GET | `/api/reports` | Metadata for the ten whitelisted reports |
| GET | `/api/reports/{key}` | Rows of one report |
| GET | `/api/{entity}` | List records, optionally with `?search=` and `?status=` |
| GET | `/api/{entity}/{id}` | Fetch one record |
| POST | `/api/{entity}` | Insert a record; returns the generated ID |
| PUT | `/api/{entity}/{id}` | Update a record (all fields required) |
| DELETE | `/api/{entity}/{id}` | Delete a record |

## Read-only endpoints

### `GET /api/health`

```json
{"status":"ok","service":"agri-supply-chain"}
```

### `GET /api/dashboard`

Returns integer counts (`farmers`, `crops`, `buyers`, `productionRecords`, `orders`, `transports`, `pendingDeliveries`, `villages`), numeric totals (`totalProduced`, `totalOrdered`), and arrays (`ordersByStatus`, `productionByCrop`, `deliveriesByStatus`, `recentOrders`). Each row in the three status/production charts has `label` and `value`; each `recentOrders` row has `orderId`, `buyer`, `farmer`, `crop`, `quantity` and `status`.

### `GET /api/options`

```json
{
  "farmers": [{"id": 1, "label": "Ramesh Patil - Malegaon Bk"}],
  "crops": [{"id": 1, "label": "Sugarcane"}],
  "buyers": [{"id": 1, "label": "Sahyadri Agro Traders"}],
  "ordersWithoutTransport": [{"id": 31, "label": "#31 - Kolhapur Dairy & Agro / Cotton (231.47 2026-10-20)"}],
  "orderStatuses": ["Pending", "Confirmed", "Shipped", "Delivered", "Cancelled"],
  "deliveryStatuses": ["Pending", "In Transit", "Delivered", "Failed"]
}
```

### `GET /api/reports`

Returns an array of `{"key", "title", "description"}` objects in display order.

| Key | Report |
|---|---|
| `production-by-crop` | Production by Crop |
| `production-by-farmer` | Production by Farmer |
| `production-by-season` | Production by Season |
| `order-status` | Orders by Status |
| `delivery-status` | Deliveries by Status |
| `top-buyers` | Top Buyers |
| `orders-without-transport` | Orders Awaiting Transport |
| `farmer-fulfilment` | Farmer Order Fulfilment |
| `crop-demand` | Crop Demand vs Production |
| `order-detail` | Full Order Detail |

### `GET /api/reports/{key}`

Executes one whitelisted read-only query and returns an array of objects keyed by SQL column aliases (Pascal_Snake_Case, e.g. `Crop`, `Total_Quantity`, `Order_ID`). Unknown keys return `404`. The same queries are available as standalone SQL in `sql/03_reports_queries.sql`.

```json
[
  {"Status": "Delivered", "Orders": 21, "Total_Quantity": 2518.48},
  {"Status": "Shipped", "Orders": 7, "Total_Quantity": 723.75}
]
```

## Entity endpoints

### Fields per entity

| Entity | Create / update form fields |
|---|---|
| `farmers` | `name`, `phone`, `address`, `village` |
| `crops` | `cropName`, `category`, `season` |
| `buyers` | `buyerName`, `phone`, `address` |
| `production` | `farmerId`, `cropId`, `quantity`, `productionDate` |
| `orders` | `buyerId`, `farmerId`, `cropId`, `quantity`, `orderDate`, `status` |
| `transport` | `orderId`, `vehicleNo`, `driverName`, `source`, `destination`, `transportDate`, `deliveryStatus` |

### `GET /api/{entity}`

```bash
curl 'http://127.0.0.1:8080/api/farmers?search=Patil'
curl 'http://127.0.0.1:8080/api/orders?status=Confirmed'
```

Returns an array of camelCase record objects, for example for `/api/farmers`:

```json
[
  {"farmerId": 1, "name": "Ramesh Patil", "phone": "9822014501",
   "address": "At Post Malegaon Bk, Tal Baramati", "village": "Malegaon Bk"}
]
```

Other entities return `cropId`/`cropName`/`category`/`season`, `buyerId`/`buyerName`/`phone`/`address`, `productionId`/`farmerId`/`farmerName`/`cropId`/`cropName`/`quantity`/`productionDate`, `orderId`/`buyerId`/`buyerName`/`farmerId`/`farmerName`/`cropId`/`cropName`/`quantity`/`orderDate`/`status`, and `transportId`/`orderId`/`buyerName`/`cropName`/`vehicleNo`/`driverName`/`source`/`destination`/`transportDate`/`deliveryStatus`. Joined name fields (`buyerName`, `farmerName`, `cropName`, as present on each record) are read-only display values.

### `GET /api/{entity}/{id}`

Returns a single record object (not wrapped in an array), or `404` when absent:

```json
{"farmerId": 1, "name": "Ramesh Patil", "phone": "9822014501",
 "address": "At Post Malegaon Bk, Tal Baramati", "village": "Malegaon Bk"}
```

### `POST /api/{entity}`

```bash
curl -X POST 'http://127.0.0.1:8080/api/farmers' \
  -d 'name=Ramesh+Patil&phone=9822014501&address=Baramati&village=Malegaon+Bk'
```

```json
{"success":true,"message":"Record created successfully.","id":21}
```

`POST` with an ID in the path returns `405`.

### `PUT /api/{entity}/{id}`

```bash
curl -X PUT 'http://127.0.0.1:8080/api/farmers/21' \
  -d 'name=Ramesh+Patil&phone=9822014501&address=Baramati&village=Nira'
```

```json
{"success":true,"message":"Record updated successfully."}
```

All fields are required on update (the frontend submits the full form). A missing ID returns `404`. `PUT` without an ID returns `405`.

### `DELETE /api/{entity}/{id}`

```bash
curl -X DELETE 'http://127.0.0.1:8080/api/farmers/21'
```

```json
{"success":true,"message":"Record deleted successfully."}
```

Deleting a master row still referenced by `production` or `orders` returns `409` (`ON DELETE RESTRICT`). Deleting an order cascades to its transport row. `DELETE` without an ID returns `405`.

## Status codes and error responses

| Status | When |
|---|---|
| `200` | Successful read or write |
| `400` | Invalid ID, missing/invalid form field, future date, invalid FK or CHECK violation |
| `404` | Unknown endpoint/report/resource, or ID not found |
| `405` | Method not allowed for the route (including `POST`/`PUT` on read-only endpoints) |
| `409` | Duplicate unique value (e.g. crop name, second transport for an order) or restricted delete |
| `500` | Unmapped database or server error (generic message only) |

Validation and business-rule errors return a readable message in `{"error": "...", "success": false}`:

```json
{"error":"Order #4 already has a transport record. An order can have only one delivery (1:1 relationship).","success":false}
```

Unmapped `SQLException`s return `{"error":"Database error. Check the server logs for details.","success":false}`; other unhandled exceptions return `{"error":"Unexpected server error. Check the server logs for details.","success":false}`. Internal SQL statements, credentials and stack traces are never sent to clients.

Static asset requests support `GET` and `HEAD`; unknown pages return a 404 HTML page, while `..` in a path returns `400` JSON and other methods return `405` JSON. CSV export is performed client-side in `reports.html` from `GET /api/reports/{key}` output (UTF-8 BOM, quoted cells).
