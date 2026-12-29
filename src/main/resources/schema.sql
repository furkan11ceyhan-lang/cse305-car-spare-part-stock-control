-- CSE305 Project #6: Car Spare Part Stock Control System
-- 13-Table Relational Schema aligned with Assignment #1 Conceptual Domain Model

CREATE TABLE employee (
    employee_id VARCHAR(32) PRIMARY KEY,
    username VARCHAR(64) NOT NULL UNIQUE,
    full_name VARCHAR(120) NOT NULL,
    role VARCHAR(24) NOT NULL CHECK (role IN ('ADMIN', 'SALES', 'PURCHASING', 'WAREHOUSE', 'MANAGER')),
    phone_number VARCHAR(32),
    password_hash VARCHAR(128) NOT NULL
);

CREATE TABLE category (
    category_id VARCHAR(32) PRIMARY KEY,
    name VARCHAR(80) NOT NULL UNIQUE,
    description VARCHAR(255)
);

CREATE TABLE warehouse (
    warehouse_id VARCHAR(32) PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    address VARCHAR(255) NOT NULL
);

CREATE TABLE shelf_location (
    location_code VARCHAR(32) PRIMARY KEY,
    warehouse_id VARCHAR(32) NOT NULL REFERENCES warehouse(warehouse_id) ON DELETE CASCADE,
    aisle VARCHAR(16) NOT NULL,
    rack VARCHAR(16) NOT NULL,
    bin_number VARCHAR(16) NOT NULL
);

CREATE TABLE spare_part (
    part_number VARCHAR(64) PRIMARY KEY,
    name VARCHAR(120) NOT NULL,
    brand VARCHAR(80) NOT NULL,
    unit_price DECIMAL(12, 2) NOT NULL CHECK (unit_price >= 0),
    stock_quantity INT NOT NULL CHECK (stock_quantity >= 0),
    minimum_stock_level INT NULL CHECK (minimum_stock_level >= 0),
    archived BOOLEAN NOT NULL DEFAULT FALSE,
    category_id VARCHAR(32) NOT NULL REFERENCES category(category_id),
    location_code VARCHAR(32) NULL REFERENCES shelf_location(location_code)
);

CREATE TABLE vehicle_model (
    model_id VARCHAR(32) PRIMARY KEY,
    make VARCHAR(64) NOT NULL,
    model_name VARCHAR(80) NOT NULL,
    production_year INT NOT NULL,
    engine_type VARCHAR(64) NOT NULL
);

CREATE TABLE spare_part_vehicle_compatibility (
    part_number VARCHAR(64) NOT NULL REFERENCES spare_part(part_number),
    model_id VARCHAR(32) NOT NULL REFERENCES vehicle_model(model_id),
    PRIMARY KEY (part_number, model_id)
);

CREATE TABLE supplier (
    supplier_id VARCHAR(32) PRIMARY KEY,
    company_name VARCHAR(120) NOT NULL,
    contact_person VARCHAR(100) NOT NULL,
    phone_number VARCHAR(32) NOT NULL,
    email VARCHAR(120) NOT NULL
);

CREATE TABLE purchase_order (
    order_id VARCHAR(32) PRIMARY KEY,
    supplier_id VARCHAR(32) NOT NULL REFERENCES supplier(supplier_id),
    employee_id VARCHAR(32) NOT NULL REFERENCES employee(employee_id),
    order_date DATE NOT NULL,
    expected_delivery_date DATE NOT NULL,
    status VARCHAR(24) NOT NULL CHECK (status IN ('OPEN', 'PARTIALLY_RECEIVED', 'RECEIVED', 'CANCELLED')),
    total_cost DECIMAL(14, 2) NOT NULL CHECK (total_cost >= 0),
    CHECK (expected_delivery_date >= order_date)
);

CREATE TABLE purchase_order_line_item (
    order_id VARCHAR(32) NOT NULL REFERENCES purchase_order(order_id) ON DELETE CASCADE,
    part_number VARCHAR(64) NOT NULL REFERENCES spare_part(part_number),
    ordered_quantity INT NOT NULL CHECK (ordered_quantity > 0),
    received_quantity INT NOT NULL DEFAULT 0 CHECK (received_quantity >= 0 AND received_quantity <= ordered_quantity),
    purchase_unit_price DECIMAL(12, 2) NOT NULL CHECK (purchase_unit_price >= 0),
    PRIMARY KEY (order_id, part_number)
);

CREATE TABLE customer (
    customer_id VARCHAR(32) PRIMARY KEY,
    name VARCHAR(120) NOT NULL,
    phone_number VARCHAR(32) NOT NULL,
    email VARCHAR(120),
    tax_number VARCHAR(32)
);

CREATE TABLE sales_order (
    sales_order_id VARCHAR(32) PRIMARY KEY,
    customer_id VARCHAR(32) NOT NULL REFERENCES customer(customer_id),
    employee_id VARCHAR(32) NOT NULL REFERENCES employee(employee_id),
    sale_date DATE NOT NULL,
    total_amount DECIMAL(14, 2) NOT NULL CHECK (total_amount >= 0),
    payment_status VARCHAR(24) NOT NULL
);

CREATE TABLE sales_order_line_item (
    sales_order_id VARCHAR(32) NOT NULL REFERENCES sales_order(sales_order_id) ON DELETE CASCADE,
    part_number VARCHAR(64) NOT NULL REFERENCES spare_part(part_number),
    sold_quantity INT NOT NULL CHECK (sold_quantity > 0),
    selling_price DECIMAL(12, 2) NOT NULL CHECK (selling_price >= 0),
    discount_rate DECIMAL(5, 2) NOT NULL DEFAULT 0 CHECK (discount_rate >= 0 AND discount_rate <= 100),
    PRIMARY KEY (sales_order_id, part_number)
);

CREATE TABLE stock_transaction (
    transaction_id VARCHAR(40) PRIMARY KEY,
    transaction_date TIMESTAMP NOT NULL,
    transaction_type VARCHAR(24) NOT NULL CHECK (transaction_type IN ('RECEIPT_IN', 'DISPATCH_OUT', 'ADJUSTMENT')),
    quantity_changed INT NOT NULL,
    reference_order_id VARCHAR(32),
    part_number VARCHAR(64) NOT NULL REFERENCES spare_part(part_number),
    employee_id VARCHAR(32) NOT NULL REFERENCES employee(employee_id)
);
