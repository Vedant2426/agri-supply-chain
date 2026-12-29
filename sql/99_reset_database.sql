-- =====================================================================
--  DESTRUCTIVE RESET SCRIPT - EXPLICIT OPT-IN ONLY
--
--  Drops all six tables of the selected database, including every row.
--  Never run this against an existing user or production database.
--  Use only on a newly created, isolated development database.
--
--  Run with:
--      mysql -u <user> -p <isolated_database_name> < sql/99_reset_database.sql
--      mysql -u <user> -p <isolated_database_name> < sql/01_schema.sql
--      mysql -u <user> -p <isolated_database_name> < sql/02_seed_data.sql
--
--  Equivalent application flag (also requires explicit confirmation):
--      java -jar target/agri-supply-chain.jar --reset-db --confirm-reset
-- =====================================================================

SET FOREIGN_KEY_CHECKS = 0;
DROP TABLE IF EXISTS transport;
DROP TABLE IF EXISTS `orders`;
DROP TABLE IF EXISTS production;
DROP TABLE IF EXISTS buyer;
DROP TABLE IF EXISTS crop;
DROP TABLE IF EXISTS farmer;
SET FOREIGN_KEY_CHECKS = 1;
