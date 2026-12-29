-- =====================================================================
--  Agriculture Supply Chain Management System
--  File   : 03_reports_queries.sql
--  Purpose: The report queries used by the Reports screen, plus a few
--           extra joins that are useful while explaining the design.
--
--  Run with:  mysql -u <user> -p <database_name> < sql/03_reports_queries.sql
--
--  R1-R10 and V2-V3 are read-only. V1 creates or replaces the view
--  `v_order_summary` (the only DDL statement in this file).
--  Runs against whichever database the connection is using.
-- =====================================================================


-- ---------------------------------------------------------------------
-- R1. Production by crop
--     Which crops the region grows, and how much of each.
-- ---------------------------------------------------------------------
SELECT c.Crop_Name                  AS Crop,
       c.Category                   AS Category,
       COUNT(DISTINCT p.Farmer_ID)  AS Farmers,
       COUNT(*)                     AS Records,
       ROUND(SUM(p.Quantity), 2)    AS Total_Quantity
  FROM production p
  JOIN crop c ON c.Crop_ID = p.Crop_ID
 GROUP BY c.Crop_ID, c.Crop_Name, c.Category
 ORDER BY Total_Quantity DESC;


-- ---------------------------------------------------------------------
-- R2. Production by farmer
-- ---------------------------------------------------------------------
SELECT f.Name                       AS Farmer,
       f.Village                    AS Village,
       COUNT(*)                     AS Records,
       ROUND(SUM(p.Quantity), 2)    AS Total_Quantity
  FROM production p
  JOIN farmer f ON f.Farmer_ID = p.Farmer_ID
 GROUP BY f.Farmer_ID, f.Name, f.Village
 ORDER BY Total_Quantity DESC;


-- ---------------------------------------------------------------------
-- R3. Production by season (Kharif vs Rabi)
-- ---------------------------------------------------------------------
SELECT c.Season                     AS Season,
       COUNT(*)                     AS Records,
       COUNT(DISTINCT p.Crop_ID)    AS Crops,
       ROUND(SUM(p.Quantity), 2)    AS Total_Quantity
  FROM production p
  JOIN crop c ON c.Crop_ID = p.Crop_ID
 GROUP BY c.Season
 ORDER BY Total_Quantity DESC;


-- ---------------------------------------------------------------------
-- R4. Orders by status - the order pipeline
-- ---------------------------------------------------------------------
SELECT o.Status                     AS Status,
       COUNT(*)                     AS Orders,
       ROUND(SUM(o.Quantity), 2)    AS Total_Quantity
  FROM `orders` o
 GROUP BY o.Status
 ORDER BY Orders DESC;


-- ---------------------------------------------------------------------
-- R5. Deliveries by status
-- ---------------------------------------------------------------------
SELECT t.Delivery_Status            AS Delivery_Status,
       COUNT(*)                     AS Deliveries
  FROM transport t
 GROUP BY t.Delivery_Status
 ORDER BY Deliveries DESC;


-- ---------------------------------------------------------------------
-- R6. Top buyers by quantity ordered
-- ---------------------------------------------------------------------
SELECT b.Buyer_Name                 AS Buyer,
       b.Address                    AS Address,
       COUNT(*)                     AS Orders,
       ROUND(SUM(o.Quantity), 2)    AS Total_Quantity
  FROM `orders` o
  JOIN buyer b ON b.Buyer_ID = o.Buyer_ID
 GROUP BY b.Buyer_ID, b.Buyer_Name, b.Address
 ORDER BY Total_Quantity DESC;


-- ---------------------------------------------------------------------
-- R7. Orders still waiting for transport
--     Because Order_ID is UNIQUE in transport, "not in transport"
--     means the 1:1 relationship has not been created yet.
-- ---------------------------------------------------------------------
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


-- ---------------------------------------------------------------------
-- R8. Farmer order fulfilment  (the FULFILLS relationship)
-- ---------------------------------------------------------------------
SELECT f.Name                       AS Farmer,
       f.Village                    AS Village,
       COUNT(*)                     AS Orders,
       ROUND(SUM(o.Quantity), 2)    AS Order_Quantity
  FROM `orders` o
  JOIN farmer f ON f.Farmer_ID = o.Farmer_ID
 GROUP BY f.Farmer_ID, f.Name, f.Village
 ORDER BY Orders DESC;


-- ---------------------------------------------------------------------
-- R9. Crop demand versus production
--     Produced and ordered are summed separately before joining, so
--     the two one-to-many relationships do not multiply each other's
--     rows (the classic fan-out problem).
-- ---------------------------------------------------------------------
SELECT c.Crop_Name                                             AS Crop,
       COALESCE(p.Produced, 0)                                 AS Produced,
       COALESCE(o.Ordered, 0)                                  AS Ordered,
       ROUND(COALESCE(o.Ordered, 0) - COALESCE(p.Produced, 0), 2) AS Difference
  FROM crop c
  LEFT JOIN (SELECT Crop_ID, SUM(Quantity) AS Produced
               FROM production GROUP BY Crop_ID) p ON p.Crop_ID = c.Crop_ID
  LEFT JOIN (SELECT Crop_ID, SUM(Quantity) AS Ordered
               FROM `orders` GROUP BY Crop_ID) o ON o.Crop_ID = c.Crop_ID
 ORDER BY Ordered DESC, Produced DESC;


-- ---------------------------------------------------------------------
-- R10. Full order detail - all six tables in one query
-- ---------------------------------------------------------------------
SELECT o.Order_ID                   AS Order_ID,
       b.Buyer_Name                 AS Buyer,
       f.Name                       AS Farmer,
       f.Village                    AS Village,
       c.Crop_Name                  AS Crop,
       o.Quantity                   AS Quantity,
       o.Order_Date                 AS Order_Date,
       o.Status                     AS Status,
       t.Vehicle_No                 AS Vehicle,
       t.Delivery_Status            AS Delivery
  FROM `orders` o
  JOIN buyer  b ON b.Buyer_ID  = o.Buyer_ID
  JOIN farmer f ON f.Farmer_ID = o.Farmer_ID
  JOIN crop   c ON c.Crop_ID   = o.Crop_ID
  LEFT JOIN transport t ON t.Order_ID = o.Order_ID
 ORDER BY o.Order_Date DESC, o.Order_ID DESC;


-- =====================================================================
--  Extra queries that are useful while explaining the design
-- =====================================================================

-- V1. A view of each order with its farmer, crop and delivery status.
CREATE OR REPLACE VIEW v_order_summary AS
SELECT o.Order_ID,
       b.Buyer_Name,
       f.Name       AS Farmer,
       c.Crop_Name  AS Crop,
       o.Quantity,
       o.Order_Date,
       o.Status,
       t.Delivery_Status
  FROM `orders` o
  JOIN buyer  b ON b.Buyer_ID  = o.Buyer_ID
  JOIN farmer f ON f.Farmer_ID = o.Farmer_ID
  JOIN crop   c ON c.Crop_ID   = o.Crop_ID
  LEFT JOIN transport t ON t.Order_ID = o.Order_ID;

-- SELECT * FROM v_order_summary WHERE Delivery_Status IS NULL;


-- V2. Referential integrity check: every foreign key must resolve.
--     All three queries should return 0.
SELECT COUNT(*) AS orphan_production_farmer
  FROM production p LEFT JOIN farmer f ON f.Farmer_ID = p.Farmer_ID
 WHERE f.Farmer_ID IS NULL;

SELECT COUNT(*) AS orphan_orders_buyer
  FROM `orders` o LEFT JOIN buyer b ON b.Buyer_ID = o.Buyer_ID
 WHERE b.Buyer_ID IS NULL;

SELECT COUNT(*) AS duplicate_transport_per_order
  FROM (SELECT Order_ID FROM transport GROUP BY Order_ID HAVING COUNT(*) > 1) d;


-- V3. The 1:1 rule in action - orders with a delivery vs without.
SELECT CASE WHEN t.Transport_ID IS NULL THEN 'No delivery record'
            ELSE 'Delivery assigned'
       END               AS Delivery_State,
       COUNT(*)          AS Orders
  FROM `orders` o
  LEFT JOIN transport t ON t.Order_ID = o.Order_ID
 GROUP BY Delivery_State;
