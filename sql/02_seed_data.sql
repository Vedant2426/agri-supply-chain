-- =====================================================================
--  Agriculture Supply Chain Management System
--  File   : 02_seed_data.sql
--  Purpose: Synthetic demonstration data so the application can be shown at once.
--  Region : Baramati / Pune district, Maharashtra
--  Run    : mysql -u <user> -p <database_name> < sql/02_seed_data.sql
--
--  NON-DESTRUCTIVE: this script contains no DROP or TRUNCATE statements. It is
--  intended for a freshly created schema; running it twice on a populated
--  database will be rejected by the primary keys rather than deleting rows.
--  All names, phone numbers and vehicle numbers are fictional placeholders.
-- =====================================================================

-- ---------------------------------------------------------------
-- FARMER  (20 rows)
-- ---------------------------------------------------------------
INSERT INTO farmer (Farmer_ID, Name, Phone, Address, Village) VALUES
(1, 'Ramesh Patil', '9822014501', 'At Post Malegaon Bk, Tal Baramati', 'Malegaon Bk'),
(2, 'Sunil Shinde', '9822014502', 'Plot 14, Market Yard, Baramati', 'Baramati'),
(3, 'Anita Deshmukh', '9822014503', 'Gat No. 212, Indapur Road', 'Indapur'),
(4, 'Vijay Kulkarni', '9822014504', 'Near Zilla Parishad School, Daund', 'Daund'),
(5, 'Manisha Jadhav', '9822014505', 'House 88, Phaltan Nagar', 'Phaltan'),
(6, 'Dattatray More', '9822014506', 'At Post Shrigonda, Tal Shrigonda', 'Shrigonda'),
(7, 'Prakash Bhosale', '9822014507', 'Jejuri Tamboli Lane', 'Jejuri'),
(8, 'Sangeeta Gaikwad', '9822014508', 'At Post Nira, Tal Purandar', 'Nira'),
(9, 'Ashok Pawar', '9822014509', 'Survey 310, Akluj Road', 'Akluj'),
(10, 'Kavita Mane', '9822014510', 'Morgaon Chowk, Tal Baramati', 'Morgaon'),
(11, 'Santosh Sawant', '9822014511', 'At Post Walchandnagar', 'Walchandnagar'),
(12, 'Rohidas Kamble', '9822014512', 'Gat 77, Khandala Phata', 'Khandala'),
(13, 'Usha Nikam', '9822014513', 'Bhigwan Bandhara Road', 'Bhigwan'),
(14, 'Ganesh Thorat', '9822014514', 'Kalas Village, Tal Indapur', 'Kalas'),
(15, 'Shobha Salunkhe', '9822014515', 'Pargaon Karkhana Road', 'Pargaon'),
(16, 'Nitin Chavan', '9822014516', 'At Post Baramati, Ward 6', 'Baramati'),
(17, 'Vaishali Jagtap', '9822014517', 'Malegaon Bk, Behind Gram Panchayat', 'Malegaon Bk'),
(18, 'Sachin Kadam', '9822014518', 'Daund Station Road', 'Daund'),
(19, 'Meena Wagh', '9822014519', 'Phaltan MIDC Colony', 'Phaltan'),
(20, 'Balu Ghodke', '9822014520', 'Shrigonda Nagar, Lane 3', 'Shrigonda');

-- ---------------------------------------------------------------
-- CROP  (15 rows)
-- ---------------------------------------------------------------
INSERT INTO crop (Crop_ID, Crop_Name, Category, Season) VALUES
(1, 'Sugarcane', 'Cash Crop', 'Kharif'),
(2, 'Onion', 'Vegetable', 'Rabi'),
(3, 'Wheat', 'Cereal', 'Rabi'),
(4, 'Soybean', 'Oilseed', 'Kharif'),
(5, 'Cotton', 'Cash Crop', 'Kharif'),
(6, 'Tur (Pigeon Pea)', 'Pulse', 'Kharif'),
(7, 'Jowar', 'Cereal', 'Kharif'),
(8, 'Bajra', 'Cereal', 'Kharif'),
(9, 'Grapes', 'Fruit', 'Rabi'),
(10, 'Pomegranate', 'Fruit', 'Kharif'),
(11, 'Tomato', 'Vegetable', 'Kharif'),
(12, 'Potato', 'Vegetable', 'Rabi'),
(13, 'Groundnut', 'Oilseed', 'Kharif'),
(14, 'Chana (Gram)', 'Pulse', 'Rabi'),
(15, 'Maize', 'Cereal', 'Kharif');

-- ---------------------------------------------------------------
-- BUYER  (12 rows)
-- ---------------------------------------------------------------
INSERT INTO buyer (Buyer_ID, Buyer_Name, Phone, Address) VALUES
(1, 'Sahyadri Agro Traders', '9890012001', 'Market Yard, Gultekdi, Pune'),
(2, 'Baramati Farmers Market', '9890012002', 'Krushi Utpanna Bazar Samiti, Baramati'),
(3, 'Mumbai Fresh Mandi', '9890012003', 'Vashi APMC Market, Navi Mumbai'),
(4, 'Nashik Grape Exporters', '9890012004', 'Pimpalgaon Basvant, Nashik'),
(5, 'Pune Organic Stores', '9890012005', 'FC Road, Shivajinagar, Pune'),
(6, 'Krishna Vegetables', '9890012006', 'Kothrud Vegetable Market, Pune'),
(7, 'Deccan Food Processing', '9890012007', 'Chakan MIDC, Pune'),
(8, 'Solapur Cotton Mills', '9890012008', 'MIDC Solapur'),
(9, 'Sangli Sugar Works', '9890012009', 'Vishrambag, Sangli'),
(10, 'Ahmednagar Pulse House', '9890012010', 'Ahmednagar Market Yard'),
(11, 'Hotel Annapurna Group', '9890012011', 'Bund Garden Road, Pune'),
(12, 'Kolhapur Dairy & Agro', '9890012012', 'Rajarampuri, Kolhapur');

-- ---------------------------------------------------------------
-- PRODUCTION  (40 rows)
-- ---------------------------------------------------------------
INSERT INTO production (Production_ID, Farmer_ID, Crop_ID, Quantity, Production_Date) VALUES
(1, 1, 1, 600.81, '2026-07-30'),
(2, 1, 2, 160.27, '2025-12-02'),
(3, 2, 2, 311.27, '2025-12-10'),
(4, 2, 3, 712.34, '2025-11-10'),
(5, 3, 3, 229.29, '2026-01-18'),
(6, 3, 4, 280.52, '2026-07-10'),
(7, 4, 4, 734.35, '2026-06-28'),
(8, 4, 5, 541.72, '2026-07-04'),
(9, 5, 5, 609.90, '2026-07-12'),
(10, 5, 6, 608.80, '2026-06-15'),
(11, 6, 6, 236.97, '2026-08-01'),
(12, 6, 7, 514.23, '2026-07-29'),
(13, 7, 7, 811.99, '2026-06-22'),
(14, 7, 8, 241.96, '2026-07-03'),
(15, 8, 9, 879.84, '2025-11-18'),
(16, 8, 10, 545.82, '2026-07-13'),
(17, 9, 9, 397.07, '2026-01-14'),
(18, 9, 11, 482.50, '2026-07-07'),
(19, 10, 12, 913.59, '2026-01-02'),
(20, 10, 2, 499.20, '2026-01-03'),
(21, 11, 1, 224.75, '2026-06-20'),
(22, 11, 5, 886.86, '2026-08-03'),
(23, 12, 13, 746.32, '2026-07-11'),
(24, 12, 7, 427.82, '2026-06-24'),
(25, 13, 11, 538.89, '2026-07-23'),
(26, 13, 12, 203.63, '2025-11-10'),
(27, 14, 1, 302.57, '2026-08-03'),
(28, 14, 3, 518.00, '2026-01-11'),
(29, 15, 2, 733.58, '2025-11-19'),
(30, 15, 14, 423.48, '2025-11-17'),
(31, 16, 4, 124.43, '2026-08-02'),
(32, 16, 6, 150.08, '2026-08-15'),
(33, 17, 13, 746.21, '2026-06-18'),
(34, 17, 15, 372.76, '2026-07-05'),
(35, 18, 10, 536.97, '2026-08-20'),
(36, 18, 8, 672.29, '2026-08-20'),
(37, 19, 9, 831.48, '2025-11-15'),
(38, 19, 5, 132.15, '2026-08-13'),
(39, 20, 14, 145.94, '2025-11-25'),
(40, 20, 15, 602.72, '2026-07-22');

-- ---------------------------------------------------------------
-- ORDERS  (35 rows)
-- ---------------------------------------------------------------
INSERT INTO `orders` (Order_ID, Buyer_ID, Quantity, Farmer_ID, Order_Date, Status, Crop_ID) VALUES
(1, 1, 112.70, 2, '2026-06-28', 'Delivered', 3),
(2, 7, 195.03, 9, '2026-06-05', 'Cancelled', 11),
(3, 12, 87.21, 7, '2026-06-15', 'Cancelled', 7),
(4, 6, 220.96, 9, '2026-06-21', 'Cancelled', 9),
(5, 10, 62.75, 18, '2026-06-16', 'Delivered', 8),
(6, 3, 128.34, 17, '2026-06-19', 'Delivered', 13),
(7, 1, 186.12, 1, '2026-06-25', 'Delivered', 1),
(8, 11, 220.26, 9, '2026-06-22', 'Delivered', 11),
(9, 12, 184.81, 4, '2026-07-16', 'Delivered', 5),
(10, 3, 78.97, 18, '2026-07-05', 'Delivered', 8),
(11, 12, 140.54, 19, '2026-07-01', 'Delivered', 9),
(12, 2, 100.83, 12, '2026-07-06', 'Delivered', 7),
(13, 6, 22.81, 2, '2026-07-04', 'Delivered', 3),
(14, 12, 164.87, 9, '2026-07-12', 'Delivered', 11),
(15, 2, 56.76, 15, '2026-07-20', 'Delivered', 14),
(16, 4, 43.62, 16, '2026-07-13', 'Delivered', 6),
(17, 8, 116.63, 7, '2026-08-10', 'Delivered', 8),
(18, 6, 99.73, 14, '2026-08-08', 'Shipped', 3),
(19, 1, 176.88, 10, '2026-08-04', 'Delivered', 2),
(20, 9, 50.26, 15, '2026-08-10', 'Shipped', 14),
(21, 3, 134.69, 10, '2026-08-26', 'Shipped', 12),
(22, 7, 163.16, 12, '2026-08-13', 'Delivered', 7),
(23, 3, 113.51, 18, '2026-08-20', 'Delivered', 10),
(24, 8, 116.19, 18, '2026-08-27', 'Delivered', 8),
(25, 9, 221.34, 19, '2026-09-04', 'Delivered', 9),
(26, 11, 29.45, 3, '2026-09-20', 'Delivered', 3),
(27, 9, 58.93, 8, '2026-09-23', 'Shipped', 9),
(28, 5, 174.91, 11, '2026-09-07', 'Shipped', 5),
(29, 1, 77.94, 12, '2026-09-03', 'Delivered', 13),
(30, 5, 177.68, 5, '2026-09-13', 'Shipped', 5),
(31, 12, 231.47, 5, '2026-10-20', 'Pending', 5),
(32, 10, 128.28, 14, '2026-10-06', 'Confirmed', 3),
(33, 7, 27.55, 11, '2026-10-07', 'Shipped', 1),
(34, 10, 104.76, 4, '2026-10-12', 'Pending', 5),
(35, 12, 166.35, 12, '2026-10-05', 'Confirmed', 13);

-- ---------------------------------------------------------------
-- TRANSPORT  (25 rows)
-- ---------------------------------------------------------------
INSERT INTO transport (Transport_ID, Order_ID, Vehicle_No, Driver_Name, Source, Destination, Transport_Date, Delivery_Status) VALUES
(1, 1, 'MH12AB1234', 'Suresh Bhoir', 'Baramati', 'Market Yard, Gultekdi, Pune', '2026-07-02', 'Delivered'),
(2, 5, 'MH12CD5678', 'Imran Mulla', 'Daund', 'Ahmednagar Market Yard', '2026-06-18', 'Delivered'),
(3, 6, 'MH42EF9012', 'Salim Pathan', 'Malegaon Bk', 'Vashi APMC Market, Navi Mumbai', '2026-06-25', 'Delivered'),
(4, 7, 'MH12GH3456', 'Vikas Sawant', 'Malegaon Bk', 'Market Yard, Gultekdi, Pune', '2026-06-27', 'Delivered'),
(5, 8, 'MH42JK7890', 'Vikas Sawant', 'Akluj', 'Bund Garden Road, Pune', '2026-06-28', 'Delivered'),
(6, 9, 'MH12LM2345', 'Suresh Bhoir', 'Daund', 'Rajarampuri, Kolhapur', '2026-07-21', 'Delivered'),
(7, 10, 'MH42NP6789', 'Dilip Sutar', 'Daund', 'Vashi APMC Market, Navi Mumbai', '2026-07-07', 'Delivered'),
(8, 11, 'MH12QR4567', 'Dilip Sutar', 'Phaltan', 'Rajarampuri, Kolhapur', '2026-07-09', 'Delivered'),
(9, 12, 'MH42ST8901', 'Salim Pathan', 'Khandala', 'Krushi Utpanna Bazar Samiti, Baramati', '2026-07-08', 'Delivered'),
(10, 13, 'MH12UV2345', 'Dilip Sutar', 'Baramati', 'Kothrud Vegetable Market, Pune', '2026-07-10', 'Delivered'),
(11, 14, 'MH42WX6789', 'Gorakh Pawar', 'Akluj', 'Rajarampuri, Kolhapur', '2026-07-14', 'Delivered'),
(12, 15, 'MH12YZ0123', 'Shankar Chavan', 'Pargaon', 'Krushi Utpanna Bazar Samiti, Baramati', '2026-07-27', 'Delivered'),
(13, 16, 'MH12AB1234', 'Dilip Sutar', 'Baramati', 'Pimpalgaon Basvant, Nashik', '2026-07-18', 'Delivered'),
(14, 17, 'MH12CD5678', 'Dilip Sutar', 'Jejuri', 'MIDC Solapur', '2026-08-12', 'Delivered'),
(15, 18, 'MH42EF9012', 'Ganesh Londhe', 'Kalas', 'Kothrud Vegetable Market, Pune', '2026-08-10', 'In Transit'),
(16, 19, 'MH12GH3456', 'Vikas Sawant', 'Morgaon', 'Market Yard, Gultekdi, Pune', '2026-08-10', 'Delivered'),
(17, 20, 'MH42JK7890', 'Iqbal Khan', 'Pargaon', 'Vishrambag, Sangli', '2026-08-16', 'In Transit'),
(18, 21, 'MH12LM2345', 'Salim Pathan', 'Morgaon', 'Vashi APMC Market, Navi Mumbai', '2026-08-28', 'In Transit'),
(19, 22, 'MH42NP6789', 'Dilip Sutar', 'Khandala', 'Chakan MIDC, Pune', '2026-08-21', 'Delivered'),
(20, 23, 'MH12QR4567', 'Dilip Sutar', 'Daund', 'Vashi APMC Market, Navi Mumbai', '2026-08-22', 'Delivered'),
(21, 24, 'MH42ST8901', 'Shankar Chavan', 'Daund', 'MIDC Solapur', '2026-08-31', 'Delivered'),
(22, 25, 'MH12UV2345', 'Ganesh Londhe', 'Phaltan', 'Vishrambag, Sangli', '2026-09-10', 'Delivered'),
(23, 26, 'MH42WX6789', 'Iqbal Khan', 'Indapur', 'Bund Garden Road, Pune', '2026-09-26', 'Delivered'),
(24, 27, 'MH12YZ0123', 'Gorakh Pawar', 'Nira', 'Vishrambag, Sangli', '2026-09-29', 'In Transit'),
(25, 28, 'MH12AB1234', 'Rafiq Shaikh', 'Walchandnagar', 'FC Road, Shivajinagar, Pune', '2026-09-15', 'Pending');

-- Keep AUTO_INCREMENT ahead of the explicit ids inserted above.
ALTER TABLE farmer AUTO_INCREMENT = 21;
ALTER TABLE crop AUTO_INCREMENT = 16;
ALTER TABLE buyer AUTO_INCREMENT = 13;
ALTER TABLE production AUTO_INCREMENT = 41;
ALTER TABLE `orders` AUTO_INCREMENT = 36;
ALTER TABLE transport AUTO_INCREMENT = 26;

-- =====================================================================
--  End of seed data
-- =====================================================================
