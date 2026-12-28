package com.vpkbiet.agri.dao;

import com.vpkbiet.agri.db.Db;
import com.vpkbiet.agri.db.SqlErrors;
import com.vpkbiet.agri.web.ApiException;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Read-only report queries used by the Reports screen.
 *
 * <p>Only the statements registered in {@link #QUERIES} can be executed.
 * The report key arrives from the browser, so using a whitelist (rather than
 * concatenating anything into the SQL) keeps the endpoint injection-proof.
 */
public class ReportDao {

    public record Report(String key, String title, String description) {
    }

    private static final Map<String, Report> REPORTS = new LinkedHashMap<>();
    private static final Map<String, String> QUERIES = new LinkedHashMap<>();

    static {
        add("production-by-crop",
                "Production by Crop",
                "Total quantity produced for every crop, with the number of farmers involved.",
                """
                SELECT c.Crop_Name            AS Crop,
                       c.Category             AS Category,
                       COUNT(DISTINCT p.Farmer_ID) AS Farmers,
                       COUNT(*)               AS Records,
                       ROUND(SUM(p.Quantity), 2) AS Total_Quantity
                  FROM production p
                  JOIN crop c ON c.Crop_ID = p.Crop_ID
                 GROUP BY c.Crop_ID, c.Crop_Name, c.Category
                 ORDER BY Total_Quantity DESC
                """);

        add("production-by-farmer",
                "Production by Farmer",
                "How much each farmer has recorded, grouped by village.",
                """
                SELECT f.Name                   AS Farmer,
                       f.Village                AS Village,
                       COUNT(*)                 AS Records,
                       ROUND(SUM(p.Quantity), 2) AS Total_Quantity
                  FROM production p
                  JOIN farmer f ON f.Farmer_ID = p.Farmer_ID
                 GROUP BY f.Farmer_ID, f.Name, f.Village
                 ORDER BY Total_Quantity DESC
                """);

        add("production-by-season",
                "Production by Season",
                "Kharif and Rabi totals, showing which season carries the supply.",
                """
                SELECT c.Season                 AS Season,
                       COUNT(*)                 AS Records,
                       COUNT(DISTINCT p.Crop_ID) AS Crops,
                       ROUND(SUM(p.Quantity), 2) AS Total_Quantity
                  FROM production p
                  JOIN crop c ON c.Crop_ID = p.Crop_ID
                 GROUP BY c.Season
                 ORDER BY Total_Quantity DESC
                """);

        add("order-status",
                "Orders by Status",
                "Order pipeline grouped by status, including the ordered quantity.",
                """
                SELECT o.Status                 AS Status,
                       COUNT(*)                 AS Orders,
                       ROUND(SUM(o.Quantity), 2) AS Total_Quantity
                  FROM `orders` o
                 GROUP BY o.Status
                 ORDER BY Orders DESC
                """);

        add("delivery-status",
                "Deliveries by Status",
                "Current state of every transport record.",
                """
                SELECT t.Delivery_Status AS Delivery_Status,
                       COUNT(*)          AS Deliveries
                  FROM transport t
                 GROUP BY t.Delivery_Status
                 ORDER BY Deliveries DESC
                """);

        add("top-buyers",
                "Top Buyers",
                "Buyers ranked by number of orders and total quantity requested.",
                """
                SELECT b.Buyer_Name             AS Buyer,
                       b.Address                AS Address,
                       COUNT(*)                 AS Orders,
                       ROUND(SUM(o.Quantity), 2) AS Total_Quantity
                  FROM `orders` o
                  JOIN buyer b ON b.Buyer_ID = o.Buyer_ID
                 GROUP BY b.Buyer_ID, b.Buyer_Name, b.Address
                 ORDER BY Total_Quantity DESC
                """);

        add("orders-without-transport",
                "Orders Awaiting Transport",
                "Orders that have no transport record yet - the 1:1 rule means these still need a vehicle.",
                """
                SELECT o.Order_ID              AS Order_ID,
                       b.Buyer_Name            AS Buyer,
                       f.Name                  AS Farmer,
                       c.Crop_Name             AS Crop,
                       o.Quantity              AS Quantity,
                       o.Order_Date            AS Order_Date,
                       o.Status                AS Status
                  FROM `orders` o
                  JOIN buyer  b ON b.Buyer_ID  = o.Buyer_ID
                  JOIN farmer f ON f.Farmer_ID = o.Farmer_ID
                  JOIN crop   c ON c.Crop_ID   = o.Crop_ID
                 WHERE o.Order_ID NOT IN (SELECT Order_ID FROM transport)
                 ORDER BY o.Order_Date
                """);

        add("farmer-fulfilment",
                "Farmer Order Fulfilment",
                "The FULFILLS relationship: how many orders each farmer has to serve.",
                """
                SELECT f.Name                   AS Farmer,
                       f.Village                AS Village,
                       COUNT(*)                 AS Orders,
                       ROUND(SUM(o.Quantity), 2) AS Order_Quantity
                  FROM `orders` o
                  JOIN farmer f ON f.Farmer_ID = o.Farmer_ID
                 GROUP BY f.Farmer_ID, f.Name, f.Village
                 ORDER BY Orders DESC
                """);

        add("crop-demand",
                "Crop Demand vs Production",
                "Compares what was produced with what has been ordered, per crop.",
                """
                SELECT c.Crop_Name AS Crop,
                       COALESCE(p.Produced, 0) AS Produced,
                       COALESCE(o.Ordered, 0)  AS Ordered,
                       ROUND(COALESCE(o.Ordered, 0) - COALESCE(p.Produced, 0), 2) AS Difference
                  FROM crop c
                  LEFT JOIN (SELECT Crop_ID, SUM(Quantity) AS Produced
                               FROM production GROUP BY Crop_ID) p ON p.Crop_ID = c.Crop_ID
                  LEFT JOIN (SELECT Crop_ID, SUM(Quantity) AS Ordered
                               FROM `orders` GROUP BY Crop_ID) o ON o.Crop_ID = c.Crop_ID
                 ORDER BY Ordered DESC, Produced DESC
                """);

        add("order-detail",
                "Full Order Detail",
                "Every order with buyer, farmer, crop and delivery information joined together.",
                """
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
                 ORDER BY o.Order_Date DESC, o.Order_ID DESC
                """);
    }

    private static void add(String key, String title, String description, String sql) {
        REPORTS.put(key, new Report(key, title, description));
        QUERIES.put(key, sql);
    }

    public List<Report> availableReports() {
        return new ArrayList<>(REPORTS.values());
    }

    public List<Map<String, Object>> run(String key) {
        String sql = QUERIES.get(key);
        if (sql == null) {
            throw ApiException.notFound("Unknown report: " + key);
        }

        List<Map<String, Object>> rows = new ArrayList<>();
        Connection conn = null;
        try {
            conn = Db.get();
            try (PreparedStatement ps = conn.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {

                ResultSetMetaData meta = rs.getMetaData();
                int cols = meta.getColumnCount();
                while (rs.next()) {
                    Map<String, Object> row = new LinkedHashMap<>();
                    for (int i = 1; i <= cols; i++) {
                        Object value = rs.getObject(i);
                        if (value instanceof Date d) {
                            value = d.toLocalDate();
                        }
                        row.put(meta.getColumnLabel(i), value);
                    }
                    rows.add(row);
                }
            }
            return rows;
        } catch (SQLException e) {
            throw SqlErrors.translate(e);
        } finally {
            Db.release(conn);
        }
    }
}
