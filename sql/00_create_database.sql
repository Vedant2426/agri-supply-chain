-- =====================================================================
--  File     : 00_create_database.sql
--  Project  : Agriculture Supply Chain Management System
--  Purpose  : Create the default database once, for manual CLI setup only.
--
--  The application itself connects to the database named in DB_URL and never
--  executes this file. For an isolated development database, choose your own
--  name in DB_URL and create that database instead.
--
--  Run with:
--      mysql -u <user> -p < sql/00_create_database.sql
-- =====================================================================

CREATE DATABASE IF NOT EXISTS agri_supply_chain
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE agri_supply_chain;
