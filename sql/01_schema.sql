-- =====================================================================
--  Agriculture Supply Chain Management System  (Direct Farmer to Consumer)
--  File     : 01_schema.sql
--  Purpose  : Creates the database and the six tables defined in the ERD.
--
--  Entities : FARMER, CROP, PRODUCTION, BUYER, ORDER, TRANSPORT
--
--  NOTE ON NAMING
--  --------------
--  ORDER is a reserved word in MySQL, so the table is named `orders`
--  and is always written with back-quotes.
--
--  Run with:
--      mysql -u <user> -p <database_name> < sql/01_schema.sql
--
--  This script is NON-DESTRUCTIVE: it creates the six tables only if they do
--  not exist, in whichever database the connection is using. To drop and
--  recreate an isolated development database, run sql/99_reset_database.sql
--  first (explicit opt-in).
-- =====================================================================


-- ---------------------------------------------------------------------
-- 1. FARMER  -- (Farmer_ID PK, Name, Phone, Address, Village)
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS farmer (
    Farmer_ID  INT          NOT NULL AUTO_INCREMENT,
    Name       VARCHAR(100) NOT NULL,
    Phone      VARCHAR(20)  NOT NULL,
    Address    VARCHAR(255) NOT NULL,
    Village    VARCHAR(100) NOT NULL,

    CONSTRAINT pk_farmer PRIMARY KEY (Farmer_ID),
    CONSTRAINT chk_farmer_phone CHECK (
        REGEXP_LIKE(Phone, '^[+]?[0-9][0-9 -]*$')
        AND CHAR_LENGTH(REGEXP_REPLACE(Phone, '[^0-9]', '')) BETWEEN 10 AND 15)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COMMENT = 'Master table: farmer contact details';


-- ---------------------------------------------------------------------
-- 2. CROP  -- (Crop_ID PK, Crop_Name, Category, Season)
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS crop (
    Crop_ID    INT          NOT NULL AUTO_INCREMENT,
    Crop_Name  VARCHAR(100) NOT NULL,
    Category   VARCHAR(50)  NOT NULL,
    Season     VARCHAR(50)  NOT NULL,

    CONSTRAINT pk_crop PRIMARY KEY (Crop_ID),
    CONSTRAINT uq_crop_name UNIQUE (Crop_Name)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COMMENT = 'Master table: crop catalogue';


-- ---------------------------------------------------------------------
-- 3. BUYER  -- (Buyer_ID PK, Buyer_Name, Phone, Address)
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS buyer (
    Buyer_ID    INT          NOT NULL AUTO_INCREMENT,
    Buyer_Name  VARCHAR(100) NOT NULL,
    Phone       VARCHAR(20)  NOT NULL,
    Address     VARCHAR(255) NOT NULL,

    CONSTRAINT pk_buyer PRIMARY KEY (Buyer_ID),
    CONSTRAINT chk_buyer_phone CHECK (
        REGEXP_LIKE(Phone, '^[+]?[0-9][0-9 -]*$')
        AND CHAR_LENGTH(REGEXP_REPLACE(Phone, '[^0-9]', '')) BETWEEN 10 AND 15)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COMMENT = 'Master table: buyer / consumer details';


-- ---------------------------------------------------------------------
-- 4. PRODUCTION  -- (Production_ID PK, Farmer_ID FK, Crop_ID FK,
--                    Quantity, Production_Date)
--
--    Relationship  FARMER (1) --- PRODUCES --- (M) PRODUCTION
--                  CROP   (1) --- IS_USED_IN - (M) PRODUCTION
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS production (
    Production_ID   INT           NOT NULL AUTO_INCREMENT,
    Farmer_ID       INT           NOT NULL,
    Crop_ID         INT           NOT NULL,
    Quantity        DECIMAL(10,2) NOT NULL,
    Production_Date DATE          NOT NULL,

    CONSTRAINT pk_production   PRIMARY KEY (Production_ID),
    CONSTRAINT fk_prod_farmer  FOREIGN KEY (Farmer_ID)
        REFERENCES farmer (Farmer_ID) ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_prod_crop    FOREIGN KEY (Crop_ID)
        REFERENCES crop (Crop_ID)     ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT chk_prod_qty    CHECK (Quantity > 0),
    KEY idx_prod_farmer (Farmer_ID),
    KEY idx_prod_crop   (Crop_ID),
    KEY idx_prod_date   (Production_Date)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COMMENT = 'Which farmer produced how much of which crop, and when';


-- ---------------------------------------------------------------------
-- 5. ORDERS  -- (Order_ID PK, Buyer_ID FK, Farmer_ID FK, Crop_ID FK,
--                Quantity, Order_Date, Status)
--
--    Relationship  BUYER  (1) --- PLACES   --- (M) ORDER
--                  FARMER (1) --- FULFILLS --- (M) ORDER
--                  CROP   (1) --- IS_ORDERED_IN (M) ORDER
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `orders` (
    Order_ID   INT           NOT NULL AUTO_INCREMENT,
    Buyer_ID   INT           NOT NULL,
    Quantity   DECIMAL(10,2) NOT NULL,
    Farmer_ID  INT           NOT NULL,
    Order_Date DATE          NOT NULL,
    Status     VARCHAR(20)   NOT NULL DEFAULT 'Pending',
    Crop_ID    INT           NOT NULL,

    CONSTRAINT pk_orders       PRIMARY KEY (Order_ID),
    CONSTRAINT fk_order_buyer  FOREIGN KEY (Buyer_ID)
        REFERENCES buyer (Buyer_ID)   ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_order_farmer FOREIGN KEY (Farmer_ID)
        REFERENCES farmer (Farmer_ID) ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_order_crop   FOREIGN KEY (Crop_ID)
        REFERENCES crop (Crop_ID)     ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT chk_order_qty   CHECK (Quantity > 0),
    CONSTRAINT chk_order_status
        CHECK (Status IN ('Pending','Confirmed','Shipped','Delivered','Cancelled')),
    KEY idx_order_buyer  (Buyer_ID),
    KEY idx_order_farmer (Farmer_ID),
    KEY idx_order_crop   (Crop_ID),
    KEY idx_order_date   (Order_Date),
    KEY idx_order_status (Status)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COMMENT = 'Buyer orders placed against a farmer and a crop';


-- ---------------------------------------------------------------------
-- 6. TRANSPORT  -- (Transport_ID PK, Order_ID FK UNIQUE, Vehicle_No,
--                   Driver_Name, Source, Destination,
--                   Transport_Date, Delivery_Status)
--
--    Relationship  ORDER (1) --- 1 : 1 --- TRANSPORT
--    The UNIQUE constraint on Order_ID enforces "at most one transport
--    record per order", exactly as marked in the ERD.
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS transport (
    Transport_ID    INT          NOT NULL AUTO_INCREMENT,
    Order_ID        INT          NOT NULL,
    Vehicle_No      VARCHAR(30)  NOT NULL,
    Driver_Name     VARCHAR(100) NOT NULL,
    Source          VARCHAR(255) NOT NULL,
    Destination     VARCHAR(255) NOT NULL,
    Transport_Date  DATE         NOT NULL,
    Delivery_Status VARCHAR(20)  NOT NULL DEFAULT 'Pending',

    CONSTRAINT pk_transport      PRIMARY KEY (Transport_ID),
    CONSTRAINT uq_transport_order UNIQUE (Order_ID),
    CONSTRAINT fk_trans_order    FOREIGN KEY (Order_ID)
        REFERENCES `orders` (Order_ID) ON UPDATE CASCADE ON DELETE CASCADE,
    CONSTRAINT chk_delivery_status
        CHECK (Delivery_Status IN ('Pending','In Transit','Delivered','Failed'))
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COMMENT = 'Vehicle / driver / route details for an order (1:1 with orders)';


-- =====================================================================
--  End of schema
-- =====================================================================
