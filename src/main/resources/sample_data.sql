-- ====================================================================
-- MEDICAL STORE MANAGEMENT SYSTEM
-- Sample Data Insertion Script (4 Rows in each of the 8 Tables)
-- ====================================================================

USE medical_store_management_system;

-- --------------------------------------------------------------------
-- 1. USERS (With cryptographically valid PBKDF2WithHmacSHA256 hashes)
-- Passwords:
--   admin            -> admin123
--   pharmacist_john  -> pharma123
--   pharmacist_sarah -> pharma123
--   cashier_mike     -> cashier123
-- --------------------------------------------------------------------
INSERT INTO `Users` (`Username`, `Password`, `FullName`, `Role`) VALUES
('admin', 'pbkdf2_sha256$210000$qgMkLx6ChbNhE+M+XP0WWw==$jQSXyd8dzfCQj1rCrPEW3c64T1TKADy1JRHvnfO789c=', 'Dr. Alexander Hayes', 'Admin'),
('pharmacist_john', 'pbkdf2_sha256$210000$0PiGj4rEPAJK0MRm1L6Lfg==$7a8EHLYdCLLehUi7nBOdl7aVn3XYc5oDVhND7xMjeIM=', 'Johnathan Doe, PharmD', 'Pharmacist'),
('pharmacist_sarah', 'pbkdf2_sha256$210000$0PiGj4rEPAJK0MRm1L6Lfg==$7a8EHLYdCLLehUi7nBOdl7aVn3XYc5oDVhND7xMjeIM=', 'Sarah Jenkins, RPh', 'Pharmacist'),
('cashier_mike', 'pbkdf2_sha256$210000$RbET/xqQejDwRxiv5x4BDA==$BNyNcUFcBcVnpIPREaF7lPG8aT7l3lSBPiEw3y5k8xE=', 'Michael Scott', 'Sales Clerk');

-- --------------------------------------------------------------------
-- 2. MEDICINES
-- --------------------------------------------------------------------
INSERT INTO `Medicines` (`MedicineName`, `Manufacturer`, `ExpiryDate`, `SellingPrice`, `Quantity`) VALUES
('Paracetamol 500mg', 'Pfizer Healthcare', '2026-12-31', 5.50, 150),
('Amoxicillin 250mg', 'GlaxoSmithKline', '2026-10-15', 12.00, 80),
('Cetirizine 10mg', 'Sun Pharma Laboratories', '2027-05-20', 4.25, 200),
('Metformin 500mg', 'Cipla Pharmaceuticals', '2026-11-30', 8.75, 120);

-- --------------------------------------------------------------------
-- 3. SUPPLIERS
-- --------------------------------------------------------------------
INSERT INTO `Suppliers` (`SupplierName`, `ContactPerson`, `Phone`, `Email`, `Address`) VALUES
('MedLife Pharmaceuticals', 'Rajesh Sharma', '+1-555-0101', 'orders@medlifepharma.com', '102 Healthcare Blvd, Metro City'),
('Apex BioLabs & Supplies', 'Elena Vance', '+1-555-0102', 'sales@apexbio.com', '45 Science Park Ave, Industrial Area'),
('Global Care Medical Dist.', 'Michael Chang', '+1-555-0103', 'contact@globalcaremed.com', '78 Logistics Hub Road, Port City'),
('Zenith Pharma Wholesale', 'David Miller', '+1-555-0104', 'distribution@zenithpharma.com', '12 Central Warehouse Way, North District');

-- --------------------------------------------------------------------
-- 4. CUSTOMERS
-- --------------------------------------------------------------------
INSERT INTO `Customers` (`CustomerName`, `Phone`, `Email`, `Address`) VALUES
('Alice Johnson', '+1-555-0201', 'alice.johnson@email.com', '14 Elm Street, Springfield'),
('Robert Smith', '+1-555-0202', 'robert.smith@email.com', '89 Maple Avenue, Oakville'),
('Clara Williams', '+1-555-0203', 'clara.w@email.com', '230 Pine Ridge Road, Riverdale'),
('Daniel Brown', '+1-555-0204', 'dbrown99@email.com', '57 Cedar Lane, Hillview');

-- --------------------------------------------------------------------
-- 5. PURCHASES (Inward Supplier Invoices)
-- --------------------------------------------------------------------
INSERT INTO `Purchases` (`SupplierID`, `UserID`, `PurchaseDate`, `PaymentMethod`, `TotalAmount`) VALUES
(1, 1, '2026-09-01', 'Bank Transfer', 350.00),
(2, 1, '2026-09-15', 'Credit Card', 720.00),
(3, 1, '2026-10-01', 'Cheque', 280.00),
(4, 1, '2026-10-10', 'NetBanking', 612.50);

-- --------------------------------------------------------------------
-- 6. PURCHASE_ITEMS (Line items for purchases)
-- --------------------------------------------------------------------
INSERT INTO `Purchase_Items` (`PurchaseID`, `MedicineID`, `Quantity`, `PurchasePrice`, `Subtotal`) VALUES
(1, 1, 100, 3.50, 350.00),
(2, 2, 80, 9.00, 720.00),
(3, 3, 100, 2.80, 280.00),
(4, 4, 70, 8.75, 612.50);

-- --------------------------------------------------------------------
-- 7. SALES (Customer Outward Invoices)
-- --------------------------------------------------------------------
INSERT INTO `Sales` (`CustomerID`, `UserID`, `SaleDate`, `Discount`, `TotalAmount`) VALUES
(1, 2, '2026-10-18', 0.00, 27.50),
(2, 2, '2026-10-19', 2.00, 34.00),
(3, 3, '2026-10-20', 1.50, 15.50),
(4, 4, '2026-10-21', 5.00, 47.50);

-- --------------------------------------------------------------------
-- 8. SALE_ITEMS (Line items for customer sales)
-- --------------------------------------------------------------------
INSERT INTO `Sale_Items` (`SaleID`, `MedicineID`, `Quantity`, `SellingPrice`, `Subtotal`) VALUES
(1, 1, 5, 5.50, 27.50),
(2, 2, 3, 12.00, 36.00),
(3, 3, 4, 4.25, 17.00),
(4, 4, 6, 8.75, 52.50);
