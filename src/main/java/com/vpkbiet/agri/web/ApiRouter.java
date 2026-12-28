package com.vpkbiet.agri.web;

import com.vpkbiet.agri.dao.BuyerDao;
import com.vpkbiet.agri.dao.CropDao;
import com.vpkbiet.agri.dao.DashboardDao;
import com.vpkbiet.agri.dao.FarmerDao;
import com.vpkbiet.agri.dao.OrderDao;
import com.vpkbiet.agri.dao.ProductionDao;
import com.vpkbiet.agri.dao.ReportDao;
import com.vpkbiet.agri.dao.TransportDao;
import com.vpkbiet.agri.model.Buyer;
import com.vpkbiet.agri.model.Crop;
import com.vpkbiet.agri.model.Farmer;
import com.vpkbiet.agri.model.Order;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Routes {@code /api/...} requests to the DAOs.
 *
 * <p>Every response is a plain Java object (record, list or map) which the
 * caller serialises with {@link Json}. Anything that goes wrong is signalled
 * by throwing {@link ApiException} with the HTTP status to use.
 */
public final class ApiRouter {

    public static final String[] ORDER_STATUSES =
            {"Pending", "Confirmed", "Shipped", "Delivered", "Cancelled"};
    public static final String[] DELIVERY_STATUSES =
            {"Pending", "In Transit", "Delivered", "Failed"};

    private final FarmerDao farmerDao = new FarmerDao();
    private final CropDao cropDao = new CropDao();
    private final BuyerDao buyerDao = new BuyerDao();
    private final ProductionDao productionDao = new ProductionDao();
    private final OrderDao orderDao = new OrderDao();
    private final TransportDao transportDao = new TransportDao();
    private final ReportDao reportDao = new ReportDao();
    private final DashboardDao dashboardDao = new DashboardDao();

    /**
     * @param path  full request path, for example {@code /api/farmers/12}
     * @param query decoded query-string parameters (may be empty)
     * @param form  decoded form body (may be empty)
     */
    public Object handle(String method, String path, Map<String, String> query, Map<String, String> form) {

        if (!path.startsWith("/api/")) {
            throw ApiException.notFound("Unknown endpoint: " + path);
        }

        String rest = path.substring("/api/".length());
        while (rest.endsWith("/")) {
            rest = rest.substring(0, rest.length() - 1);
        }
        String[] parts = rest.split("/");

        if (parts.length >= 1) {
            boolean readOnlyEndpoint = switch (parts[0]) {
                case "health", "dashboard", "options", "reports" -> true;
                default -> false;
            };
            if (readOnlyEndpoint && !"GET".equals(method)) {
                throw new ApiException(405,
                        "The " + parts[0] + " endpoint only supports GET requests.");
            }

            switch (parts[0]) {
                case "health" -> {
                    return Map.of("status", "ok", "service", "agri-supply-chain");
                }
                case "dashboard" -> {
                    return dashboardDao.stats();
                }
                case "options" -> {
                    return options();
                }
                case "reports" -> {
                    if (parts.length == 1) {
                        return reportDao.availableReports();
                    }
                    return reportDao.run(parts[1]);
                }
                default -> {
                    // fall through to the entity handlers below
                }
            }
        }

        String entity = parts[0];
        Integer id = parts.length > 1 ? parseId(parts[1]) : null;
        if (parts.length > 2) {
            throw ApiException.notFound("Too many path segments: " + path);
        }

        return switch (method) {
            case "GET" -> id == null ? list(entity, query) : read(entity, id);
            case "POST" -> id == null ? create(entity, form) : methodNotAllowed(method);
            case "PUT" -> id != null ? update(entity, id, form) : methodNotAllowed(method);
            case "DELETE" -> id != null ? delete(entity, id) : methodNotAllowed(method);
            default -> methodNotAllowed(method);
        };
    }

    private Object methodNotAllowed(String method) {
        throw new ApiException(405, "HTTP method " + method + " is not supported for this resource.");
    }

    private static Integer parseId(String raw) {
        try {
            int v = Integer.parseInt(raw);
            if (v <= 0) {
                throw ApiException.badRequest("Identifier must be a positive number.");
            }
            return v;
        } catch (NumberFormatException e) {
            throw ApiException.badRequest("Identifier must be a number, got: " + raw);
        }
    }

    // ------------------------------------------------------------------
    //  List / read
    // ------------------------------------------------------------------

    private Object list(String entity, Map<String, String> query) {
        String search = query.getOrDefault("search", "");
        return switch (entity) {
            case "farmers" -> farmerDao.findAll(search);
            case "crops" -> cropDao.findAll(search);
            case "buyers" -> buyerDao.findAll(search);
            case "production" -> productionDao.findAll(search);
            case "orders" -> orderDao.findAll(search, query.getOrDefault("status", ""));
            case "transport" -> transportDao.findAll(search);
            default -> throw ApiException.notFound("Unknown resource: " + entity);
        };
    }

    private Object read(String entity, int id) {
        return switch (entity) {
            case "farmers" -> require(farmerDao.findById(id), "Farmer", id);
            case "crops" -> require(cropDao.findById(id), "Crop", id);
            case "buyers" -> require(buyerDao.findById(id), "Buyer", id);
            case "production" -> require(productionDao.findById(id), "Production record", id);
            case "orders" -> require(orderDao.findById(id), "Order", id);
            case "transport" -> require(transportDao.findById(id), "Transport record", id);
            default -> throw ApiException.notFound("Unknown resource: " + entity);
        };
    }

    private static <T> T require(T value, String label, int id) {
        if (value == null) {
            throw ApiException.notFound(label + " " + id + " was not found.");
        }
        return value;
    }

    // ------------------------------------------------------------------
    //  Create
    // ------------------------------------------------------------------

    private Object create(String entity, Map<String, String> f) {
        int newId = switch (entity) {
            case "farmers" -> farmerDao.insert(
                    Forms.text(f, "name", "Farmer name", 100),
                    Forms.phone(f, "phone", "Phone"),
                    Forms.text(f, "address", "Address"),
                    Forms.text(f, "village", "Village", 100));

            case "crops" -> cropDao.insert(
                    Forms.text(f, "cropName", "Crop name", 100),
                    Forms.text(f, "category", "Category", 50),
                    Forms.text(f, "season", "Season", 50));

            case "buyers" -> buyerDao.insert(
                    Forms.text(f, "buyerName", "Buyer name", 100),
                    Forms.phone(f, "phone", "Phone"),
                    Forms.text(f, "address", "Address"));

            case "production" -> {
                LocalDate date = Forms.date(f, "productionDate", "Production date");
                rejectFutureDate(date, "Production date");
                yield productionDao.insert(
                        Forms.integer(f, "farmerId", "Farmer"),
                        Forms.integer(f, "cropId", "Crop"),
                        Forms.quantity(f, "quantity", "Quantity"),
                        date);
            }

            case "orders" -> {
                LocalDate date = Forms.date(f, "orderDate", "Order date");
                rejectFutureDate(date, "Order date");
                yield orderDao.insert(
                        Forms.integer(f, "buyerId", "Buyer"),
                        Forms.integer(f, "farmerId", "Farmer"),
                        Forms.integer(f, "cropId", "Crop"),
                        Forms.quantity(f, "quantity", "Quantity"),
                        date,
                        Forms.choice(f, "status", "Status", ORDER_STATUSES));
            }

            case "transport" -> {
                int orderId = Forms.integer(f, "orderId", "Order");
                ensureOrderHasNoTransport(orderId, null);
                yield transportDao.insert(
                        orderId,
                        Forms.text(f, "vehicleNo", "Vehicle number", 30),
                        Forms.text(f, "driverName", "Driver name", 100),
                        Forms.text(f, "source", "Source"),
                        Forms.text(f, "destination", "Destination"),
                        Forms.date(f, "transportDate", "Transport date"),
                        Forms.choice(f, "deliveryStatus", "Delivery status", DELIVERY_STATUSES));
            }

            default -> throw ApiException.notFound("Unknown resource: " + entity);
        };

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("success", true);
        response.put("message", "Record created successfully.");
        response.put("id", newId);
        return response;
    }

    // ------------------------------------------------------------------
    //  Update
    // ------------------------------------------------------------------

    private Object update(String entity, int id, Map<String, String> f) {
        boolean changed = switch (entity) {
            case "farmers" -> {
                read("farmers", id);
                yield farmerDao.update(id,
                        Forms.text(f, "name", "Farmer name", 100),
                        Forms.phone(f, "phone", "Phone"),
                        Forms.text(f, "address", "Address"),
                        Forms.text(f, "village", "Village", 100));
            }
            case "crops" -> {
                read("crops", id);
                yield cropDao.update(id,
                        Forms.text(f, "cropName", "Crop name", 100),
                        Forms.text(f, "category", "Category", 50),
                        Forms.text(f, "season", "Season", 50));
            }
            case "buyers" -> {
                read("buyers", id);
                yield buyerDao.update(id,
                        Forms.text(f, "buyerName", "Buyer name", 100),
                        Forms.phone(f, "phone", "Phone"),
                        Forms.text(f, "address", "Address"));
            }
            case "production" -> {
                read("production", id);
                LocalDate date = Forms.date(f, "productionDate", "Production date");
                rejectFutureDate(date, "Production date");
                yield productionDao.update(id,
                        Forms.integer(f, "farmerId", "Farmer"),
                        Forms.integer(f, "cropId", "Crop"),
                        Forms.quantity(f, "quantity", "Quantity"),
                        date);
            }
            case "orders" -> {
                read("orders", id);
                LocalDate date = Forms.date(f, "orderDate", "Order date");
                rejectFutureDate(date, "Order date");
                yield orderDao.update(id,
                        Forms.integer(f, "buyerId", "Buyer"),
                        Forms.integer(f, "farmerId", "Farmer"),
                        Forms.integer(f, "cropId", "Crop"),
                        Forms.quantity(f, "quantity", "Quantity"),
                        date,
                        Forms.choice(f, "status", "Status", ORDER_STATUSES));
            }
            case "transport" -> {
                read("transport", id);
                int orderId = Forms.integer(f, "orderId", "Order");
                ensureOrderHasNoTransport(orderId, id);
                yield transportDao.update(id,
                        orderId,
                        Forms.text(f, "vehicleNo", "Vehicle number", 30),
                        Forms.text(f, "driverName", "Driver name", 100),
                        Forms.text(f, "source", "Source"),
                        Forms.text(f, "destination", "Destination"),
                        Forms.date(f, "transportDate", "Transport date"),
                        Forms.choice(f, "deliveryStatus", "Delivery status", DELIVERY_STATUSES));
            }
            default -> throw ApiException.notFound("Unknown resource: " + entity);
        };

        if (!changed) {
            throw ApiException.notFound("Record " + id + " was not found.");
        }
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("success", true);
        response.put("message", "Record updated successfully.");
        return response;
    }

    // ------------------------------------------------------------------
    //  Delete
    // ------------------------------------------------------------------

    private Object delete(String entity, int id) {
        boolean removed = switch (entity) {
            case "farmers" -> farmerDao.delete(id);
            case "crops" -> cropDao.delete(id);
            case "buyers" -> buyerDao.delete(id);
            case "production" -> productionDao.delete(id);
            case "orders" -> orderDao.delete(id);
            case "transport" -> transportDao.delete(id);
            default -> throw ApiException.notFound("Unknown resource: " + entity);
        };

        if (!removed) {
            throw ApiException.notFound("Record " + id + " was not found.");
        }
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("success", true);
        response.put("message", "Record deleted successfully.");
        return response;
    }

    // ------------------------------------------------------------------
    //  Dropdown data
    // ------------------------------------------------------------------

    private Object options() {
        Map<String, Object> out = new LinkedHashMap<>();

        List<Map<String, Object>> farmers = new ArrayList<>();
        for (Farmer f : farmerDao.findAll("")) {
            farmers.add(Map.of("id", f.farmerId(), "label", f.name() + " - " + f.village()));
        }
        out.put("farmers", farmers);

        List<Map<String, Object>> crops = new ArrayList<>();
        for (Crop c : cropDao.findAll("")) {
            crops.add(Map.of("id", c.cropId(), "label", c.cropName()));
        }
        out.put("crops", crops);

        List<Map<String, Object>> buyers = new ArrayList<>();
        for (Buyer b : buyerDao.findAll("")) {
            buyers.add(Map.of("id", b.buyerId(), "label", b.buyerName()));
        }
        out.put("buyers", buyers);

        List<Map<String, Object>> freeOrders = new ArrayList<>();
        for (Order o : transportDao.findOrdersWithoutTransport(null)) {
            String label = "#" + o.orderId() + " - " + o.buyerName() + " / " + o.cropName()
                    + " (" + o.quantity().toPlainString() + " " + o.orderDate() + ")";
            freeOrders.add(Map.of("id", o.orderId(), "label", label));
        }
        out.put("ordersWithoutTransport", freeOrders);

        out.put("orderStatuses", List.of(ORDER_STATUSES));
        out.put("deliveryStatuses", List.of(DELIVERY_STATUSES));
        return out;
    }

    // ------------------------------------------------------------------
    //  Business rules
    // ------------------------------------------------------------------

    /**
     * Enforces the 1:1 ORDER - TRANSPORT rule in application code so the
     * user sees a clear message instead of a raw duplicate-key error. The
     * UNIQUE constraint on transport.Order_ID remains the real guarantee.
     */
    private void ensureOrderHasNoTransport(int orderId, Integer currentTransportId) {
        var existing = transportDao.findByOrderId(orderId);
        if (existing == null) {
            return;
        }
        if (currentTransportId == null || existing.transportId() != currentTransportId) {
            throw ApiException.conflict(
                    "Order #" + orderId + " already has a transport record. "
                            + "An order can have only one delivery (1:1 relationship).");
        }
    }

    private static void rejectFutureDate(LocalDate date, String label) {
        if (date.isAfter(LocalDate.now().plusDays(1))) {
            throw ApiException.badRequest(label + " cannot be in the future.");
        }
    }
}
