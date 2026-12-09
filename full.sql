CREATE DATABASE IF NOT EXISTS velora_mart
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_0900_ai_ci;

USE velora_mart;

SELECT DATABASE();

-- =====================================================================
-- 1. DROP EXISTING TABLES 
-- =====================================================================

SET FOREIGN_KEY_CHECKS = 0;

DROP TABLE IF EXISTS Receipt;
DROP TABLE IF EXISTS Sales_Details;
DROP TABLE IF EXISTS Sales_Transactions;
DROP TABLE IF EXISTS Inventory;
DROP TABLE IF EXISTS Product;
DROP TABLE IF EXISTS Discount;
DROP TABLE IF EXISTS Payment_Method;
DROP TABLE IF EXISTS Cashier_Login;
DROP TABLE IF EXISTS Category;

SET FOREIGN_KEY_CHECKS = 1;


-- =====================================================================
-- 2. CREATE TABLES
-- =====================================================================

CREATE TABLE Category (
    Category_ID   INT NOT NULL AUTO_INCREMENT,
    Category_Name VARCHAR(60) NOT NULL,
    Description   VARCHAR(150) DEFAULT NULL,
    Status        ENUM('Active','Inactive') NOT NULL DEFAULT 'Active',

    PRIMARY KEY (Category_ID),
    UNIQUE KEY uq_category_name (Category_Name),

    CONSTRAINT chk_category_name
        CHECK (CHAR_LENGTH(TRIM(Category_Name)) > 0)

) ENGINE=InnoDB;


CREATE TABLE Cashier_Login (
    Cashier_ID INT NOT NULL AUTO_INCREMENT,
    Username   VARCHAR(40)  NOT NULL,
    Password   VARCHAR(255) NOT NULL,
    Full_Name  VARCHAR(100) NOT NULL,
    Role       VARCHAR(30)  NOT NULL,
    Status     ENUM('Active','Inactive') NOT NULL DEFAULT 'Active',

    PRIMARY KEY (Cashier_ID),
    UNIQUE KEY uq_cashier_username (Username),

    CONSTRAINT chk_cashier_fullname
        CHECK (CHAR_LENGTH(TRIM(Full_Name)) > 0),

    CONSTRAINT chk_cashier_role
        CHECK (Role IN ('Admin','Supervisor','Cashier'))

) ENGINE=InnoDB;


CREATE TABLE Payment_Method (
    Payment_Method_ID INT NOT NULL AUTO_INCREMENT,
    Method_Name       VARCHAR(40)  NOT NULL,
    Description       VARCHAR(100) DEFAULT NULL,
    Status            ENUM('Active','Inactive') NOT NULL DEFAULT 'Active',

    PRIMARY KEY (Payment_Method_ID),
    UNIQUE KEY uq_method_name (Method_Name)

) ENGINE=InnoDB;


CREATE TABLE Discount (
    Discount_ID    INT NOT NULL AUTO_INCREMENT,
    Discount_Name  VARCHAR(60) NOT NULL,
    Discount_Type  ENUM('Percentage','Fixed Amount') NOT NULL,
    Discount_Value DECIMAL(7,2) NOT NULL,
    Min_Amount     DECIMAL(10,2) NOT NULL DEFAULT 0,
    Start_Date     DATE NOT NULL,
    End_Date       DATE NOT NULL,
    Status         ENUM('Active','Inactive') NOT NULL DEFAULT 'Active',

    PRIMARY KEY (Discount_ID),

    CONSTRAINT chk_discount_value
        CHECK (Discount_Value >= 0),

    CONSTRAINT chk_discount_percentage
        CHECK (Discount_Type = 'Fixed Amount' OR Discount_Value <= 100),

    CONSTRAINT chk_discount_min_amount
        CHECK (Min_Amount >= 0),

    CONSTRAINT chk_discount_dates
        CHECK (End_Date >= Start_Date)

) ENGINE=InnoDB;


CREATE TABLE Product (
    Product_ID     INT NOT NULL AUTO_INCREMENT,
    Category_ID    INT NOT NULL,
    Product_Name   VARCHAR(100) NOT NULL,
    Description    VARCHAR(150) DEFAULT NULL,
    Price          DECIMAL(10,2) NOT NULL,
    Unit           VARCHAR(20) DEFAULT NULL,
    Stock_Quantity INT NOT NULL DEFAULT 0,
    Barcode        VARCHAR(30) DEFAULT NULL,
    Image_Path     VARCHAR(255) DEFAULT NULL,
    Status         ENUM('Active','Inactive') NOT NULL DEFAULT 'Active',

    PRIMARY KEY (Product_ID),
    UNIQUE KEY uq_product_barcode (Barcode),
    KEY idx_product_name (Product_Name),

    CONSTRAINT fk_product_category
        FOREIGN KEY (Category_ID)
        REFERENCES Category(Category_ID)
        ON DELETE RESTRICT
        ON UPDATE CASCADE,

    CONSTRAINT chk_product_name
        CHECK (CHAR_LENGTH(TRIM(Product_Name)) > 0),

    CONSTRAINT chk_product_price
        CHECK (Price >= 0),

    CONSTRAINT chk_product_stock
        CHECK (Stock_Quantity >= 0)

) ENGINE=InnoDB;


CREATE TABLE Inventory (
    Inventory_ID  INT NOT NULL AUTO_INCREMENT,
    Product_ID    INT NOT NULL,
    Current_Stock INT NOT NULL DEFAULT 0,
    Reorder_Stock INT NOT NULL DEFAULT 10,
    Date_Uploaded DATE DEFAULT NULL,

    PRIMARY KEY (Inventory_ID),
    UNIQUE KEY uq_inventory_product (Product_ID),

    CONSTRAINT fk_inventory_product
        FOREIGN KEY (Product_ID)
        REFERENCES Product(Product_ID)
        ON DELETE RESTRICT
        ON UPDATE CASCADE,

    CONSTRAINT chk_inventory_current
        CHECK (Current_Stock >= 0),

    CONSTRAINT chk_inventory_reorder
        CHECK (Reorder_Stock >= 0)

) ENGINE=InnoDB;


CREATE TABLE Sales_Transactions (
    Sale_ID           INT NOT NULL AUTO_INCREMENT,
    Cashier_ID        INT NOT NULL,
    Payment_Method_ID INT NOT NULL,
    Discount_ID       INT NOT NULL,
    Sale_Date         DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    Subtotal          DECIMAL(10,2) NOT NULL,
    Discount_Amount   DECIMAL(10,2) NOT NULL DEFAULT 0,
    Total_Amount      DECIMAL(10,2) NOT NULL,
    Reference_No      VARCHAR(50) DEFAULT NULL,
    Payment_Status    VARCHAR(20) NOT NULL DEFAULT 'Paid',

    PRIMARY KEY (Sale_ID),
    UNIQUE KEY uq_sales_reference (Reference_No),
    KEY idx_sales_date (Sale_Date),

    CONSTRAINT fk_sales_cashier
        FOREIGN KEY (Cashier_ID)
        REFERENCES Cashier_Login(Cashier_ID)
        ON DELETE RESTRICT
        ON UPDATE CASCADE,

    CONSTRAINT fk_sales_payment_method
        FOREIGN KEY (Payment_Method_ID)
        REFERENCES Payment_Method(Payment_Method_ID)
        ON DELETE RESTRICT
        ON UPDATE CASCADE,

    CONSTRAINT fk_sales_discount
        FOREIGN KEY (Discount_ID)
        REFERENCES Discount(Discount_ID)
        ON DELETE RESTRICT
        ON UPDATE CASCADE,

    CONSTRAINT chk_sales_subtotal
        CHECK (Subtotal >= 0),

    CONSTRAINT chk_sales_discount_amount
        CHECK (Discount_Amount >= 0 AND Discount_Amount <= Subtotal),

    CONSTRAINT chk_sales_total
        CHECK (Total_Amount = Subtotal - Discount_Amount),

    CONSTRAINT chk_sales_payment_status
        CHECK (Payment_Status IN ('Paid','Pending','Refunded','Voided'))

) ENGINE=InnoDB AUTO_INCREMENT=1001;


CREATE TABLE Sales_Details (
    SaleDetail_ID INT NOT NULL AUTO_INCREMENT,
    Sale_ID       INT NOT NULL,
    Product_ID    INT NOT NULL,
    Quantity      INT NOT NULL,
    Unit_Price    DECIMAL(10,2) NOT NULL,
    Discount      DECIMAL(10,2) NOT NULL DEFAULT 0,
    Subtotal      DECIMAL(10,2) NOT NULL,

    PRIMARY KEY (SaleDetail_ID),

    CONSTRAINT fk_details_sale
        FOREIGN KEY (Sale_ID)
        REFERENCES Sales_Transactions(Sale_ID)
        ON DELETE RESTRICT
        ON UPDATE CASCADE,

    CONSTRAINT fk_details_product
        FOREIGN KEY (Product_ID)
        REFERENCES Product(Product_ID)
        ON DELETE RESTRICT
        ON UPDATE CASCADE,

    CONSTRAINT chk_details_quantity
        CHECK (Quantity > 0),

    CONSTRAINT chk_details_unit_price
        CHECK (Unit_Price >= 0),

    CONSTRAINT chk_details_discount
        CHECK (Discount >= 0),

    CONSTRAINT chk_details_subtotal
        CHECK (Subtotal = (Quantity * Unit_Price) - Discount)

) ENGINE=InnoDB;


CREATE TABLE Receipt (
    Receipt_ID     INT NOT NULL AUTO_INCREMENT,
    Sale_ID        INT NOT NULL,
    Receipt_Number VARCHAR(50) NOT NULL,
    Receipt_Date   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    Total_Items    INT NOT NULL,
    Total_Amount   DECIMAL(10,2) NOT NULL,
    Receipt_Image  VARCHAR(255) DEFAULT NULL,

    PRIMARY KEY (Receipt_ID),
    UNIQUE KEY uq_receipt_sale (Sale_ID),
    UNIQUE KEY uq_receipt_number (Receipt_Number),

    CONSTRAINT fk_receipt_sale
        FOREIGN KEY (Sale_ID)
        REFERENCES Sales_Transactions(Sale_ID)
        ON DELETE RESTRICT
        ON UPDATE CASCADE,

    CONSTRAINT chk_receipt_items
        CHECK (Total_Items > 0),

    CONSTRAINT chk_receipt_amount
        CHECK (Total_Amount >= 0)

) ENGINE=InnoDB;


-- =====================================================================
-- 3. SAMPLE DATA
-- Run this section only once (IDs are explicit practice values).
-- =====================================================================

INSERT INTO Category (Category_ID, Category_Name, Description) VALUES
    (1,  'Grocery',       'Daily food staples'),
    (2,  'Dairy',         'Milk and dairy'),
    (3,  'Bakery',        'Bread and baked goods'),
    (4,  'Beverages',     'Drinks and water'),
    (5,  'Snacks',        'Chips and treats'),
    (6,  'Household',     'Cleaning supplies'),
    (7,  'Personal Care', 'Bath essentials'),
    (8,  'Frozen',        'Frozen food packs'),
    (9,  'Produce',       'Fresh fruits'),
    (10, 'Stationery',    'School supplies');

INSERT INTO Category (Category_Name) VALUES ('Seasonal'); 

INSERT INTO Cashier_Login
    (Cashier_ID, Username, Password, Full_Name, Role)
VALUES
    (1, 'alex.dc',     '********', 'Alex Dela Cruz', 'Admin'),
    (2, 'bea.santos',  '********', 'Bea Santos',     'Cashier'),
    (3, 'ricky.rmos', '********', 'Ricky Ramos', 'Cashier'),
    (4, 'frecyy', '********', 'Frecy Mae Miano', 'Supervisor'),
    (5, 'enzyyyy', '********', 'Enzy Mae', 'Supervisor');

INSERT INTO Cashier_login (Username, Password, Full_Name, Role) VALUES ('new.cashier','********','New Cashier','Cashier');


INSERT INTO Payment_Method (Payment_Method_ID, Method_Name, Description) VALUES
    (1, 'Cash',        'Cash payment'),
    (2, 'GCash',       'E-wallet'),
    (3, 'Maya',        'E-wallet');


INSERT INTO Discount
    (Discount_ID, Discount_Name, Discount_Type, Discount_Value,
     Min_Amount, Start_Date, End_Date, Status)
VALUES
    (1, 'No Discount',    'Fixed Amount', 0,  0,   '2026-01-01', '2027-12-31', 'Active'),
    (2, 'Senior Citizen', 'Percentage',   20, 0,   '2026-01-01', '2027-12-31', 'Active'),
    (3, 'Student Promo',  'Percentage',   10, 50,  '2026-10-01', '2026-12-31', 'Active'),
    (4, 'Weekend Sale',   'Percentage',   5,  100, '2026-10-01', '2026-12-31', 'Active');


INSERT INTO Product
    (Product_ID, Category_ID, Product_Name, Description, Price,
     Unit, Stock_Quantity, Barcode, Status)
VALUES
    (101, 1,  'Rice',               'Regular milled rice',     55,  'kg',     146, '4800000000101', 'Active'),
    (102, 2,  'Fresh Milk',         'Full-cream milk',         89,  'bottle',  42, '4800000000102', 'Active'),
    (103, 3,  'Bread Loaf',         'Sliced loaf bread',       65,  'loaf',    27, '4800000000103', 'Active'),
    (104, 4,  'Bottled Water',      'Purified water',          20,  'bottle',  73, '4800000000104', 'Active'),
    (105, 5,  'Potato Chips',       'Salted chips',            35,  'pack',    49, '4800000000105', 'Active'),
    (106, 6,  'Dishwashing Liquid', 'Lemon dishwashing liquid',75,  'bottle',  19, '4800000000106', 'Active'),
    (107, 7,  'Shampoo Pack',       'Shampoo sachets',         48,  'pack',    57, '4800000000107', 'Active'),
    (108, 8,  'Frozen Nuggets',     'Frozen chicken nuggets',  180, 'pack',    15, '4800000000108', 'Active'),
    (109, 9,  'Bananas',            'Fresh bananas',           12,  'kg',      65, '4800000000109', 'Active'),
    (110, 10, 'Notebook',           'Ruled notebook',          28,  'piece',   89, '4800000000110', 'Active');

INSERT INTO Product (Category_ID, Product_Name, Description, Price, Unit, Stock_Quantity, Status) 
VALUES
(11,'Canned Tuna', 'Can of tuna',32, 'can', 25,'Active');


INSERT INTO Inventory
    (Inventory_ID, Product_ID, Current_Stock, Reorder_Stock, Date_Uploaded)
VALUES
    (5001, 101, 146, 20, '2026-10-01'),
    (5002, 102, 42,  10, '2026-10-01'),
    (5003, 103, 27,  10, '2026-10-01'),
    (5004, 104, 73,  20, '2026-10-01'),
    (5005, 105, 49,  15, '2026-10-01'),
    (5006, 106, 19,  8,  '2026-10-01'),
    (5007, 107, 57,  12, '2026-10-01'),
    (5008, 108, 15,  10, '2026-10-01'),
    (5009, 109, 65,  15, '2026-10-01');

INSERT INTO Inventory
    (Inventory_ID, Product_ID, Current_Stock, Reorder_Stock, Date_Uploaded)
VALUES
    (5010, 110, 10,  15, '2026-12-04');

-- Sales transactions (historical practice data)
INSERT INTO Sales_Transactions
    (Sale_ID, Cashier_ID, Payment_Method_ID, Discount_ID, Sale_Date,
     Subtotal, Discount_Amount, Total_Amount, Reference_No, Payment_Status)
VALUES
    (1001, 2, 1, 1, '2026-10-01 09:15:00', 170.00,  0.00,  170.00, 'REF-1001', 'Paid'),
    (1002, 3, 3, 2, '2026-10-01 14:30:00', 154.00,  30.80, 123.20, 'REF-1002', 'Paid'),
    (1003, 2, 2, 4, '2026-10-03 10:05:00', 430.00,  21.50, 408.50, 'REF-1003', 'Paid'),
    (1004, 4, 2, 3, '2026-10-03 16:45:00', 160.00,  16.00, 144.00, 'REF-1004', 'Paid'),
    (1005, 3, 1, 1, '2026-10-05 11:20:00', 134.00,  0.00,  134.00, 'REF-1005', 'Paid'),
    (1006, 2, 3, 1, '2026-10-05 18:00:00', 453.00,  0.00,  453.00, 'REF-1006', 'Paid');


-- Sales details (each sale's lines add up to its Subtotal)
INSERT INTO Sales_Details
    (Sale_ID, Product_ID, Quantity, Unit_Price, Discount, Subtotal)
VALUES
    (1001, 101, 2, 55.00,  0, 110.00),
    (1001, 104, 3, 20.00,  0, 60.00),

    (1002, 102, 1, 89.00,  0, 89.00),
    (1002, 103, 1, 65.00,  0, 65.00),

    (1003, 108, 2, 180.00, 0, 360.00),
    (1003, 105, 2, 35.00,  0, 70.00),

    (1004, 110, 4, 28.00,  0, 112.00),
    (1004, 107, 1, 48.00,  0, 48.00),

    (1005, 109, 2, 12.00,  0, 24.00),
    (1005, 106, 1, 75.00,  0, 75.00),
    (1005, 105, 1, 35.00,  0, 35.00),

    (1006, 101, 5, 55.00,  0, 275.00),
    (1006, 102, 2, 89.00,  0, 178.00);


-- Receipts (Total_Items = total quantity on the sale)
INSERT INTO Receipt
    (Sale_ID, Receipt_Number, Receipt_Date, Total_Items, Total_Amount)
VALUES
    (1001, 'RCPT-1001', '2026-10-01 09:15:00', 5, 170.00),
    (1002, 'RCPT-1002', '2026-10-01 14:30:00', 2, 123.20),
    (1003, 'RCPT-1003', '2026-10-03 10:05:00', 4, 408.50),
    (1004, 'RCPT-1004', '2026-10-03 16:45:00', 5, 144.00),
    (1005, 'RCPT-1005', '2026-10-05 11:20:00', 4, 134.00),
    (1006, 'RCPT-1006', '2026-10-05 18:00:00', 7, 453.00);


-- =====================================================================
-- 4. VERIFICATION
-- =====================================================================

SHOW TABLES;

DESCRIBE Category;
DESCRIBE Cashier_Login;
DESCRIBE Payment_Method;
DESCRIBE Discount;
DESCRIBE Product;
DESCRIBE Inventory;
DESCRIBE Sales_Transactions;
DESCRIBE Sales_Details;
DESCRIBE Receipt;

SELECT * FROM Category;
SELECT * FROM Cashier_Login;
SELECT * FROM Payment_Method;
SELECT * FROM Discount;
SELECT * FROM Product;
SELECT * FROM Inventory;
SELECT * FROM Sales_Transactions;
SELECT * FROM Sales_Details;
SELECT * FROM Receipt;

-- Foreign key map
SELECT
    table_name,
    column_name,
    referenced_table_name,
    referenced_column_name
FROM information_schema.key_column_usage
WHERE table_schema = 'velora_mart'
AND referenced_table_name IS NOT NULL
ORDER BY table_name, column_name;

-- CHECK constraints
SELECT
    tc.table_name,
    tc.constraint_name,
    cc.check_clause
FROM information_schema.table_constraints AS tc
JOIN information_schema.check_constraints AS cc
    ON tc.constraint_schema = cc.constraint_schema
    AND tc.constraint_name = cc.constraint_name
WHERE tc.table_schema = 'velora_mart'
AND tc.constraint_type = 'CHECK'
ORDER BY tc.table_name, tc.constraint_name;

-- Product vs Inventory stock sync check (should return no rows)
SELECT
    p.Product_ID,
    p.Product_Name,
    p.Stock_Quantity,
    i.Current_Stock
FROM Product p
JOIN Inventory i ON p.Product_ID = i.Product_ID
WHERE p.Stock_Quantity <> i.Current_Stock;

-- Sale subtotal vs detail lines check (should return no rows)
SELECT
    s.Sale_ID,
    s.Subtotal,
    SUM(d.Subtotal) AS Detail_Total
FROM Sales_Transactions s
JOIN Sales_Details d ON s.Sale_ID = d.Sale_ID
GROUP BY s.Sale_ID, s.Subtotal
HAVING s.Subtotal <> SUM(d.Subtotal);
    