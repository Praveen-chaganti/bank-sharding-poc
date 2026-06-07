CREATE TABLE IF NOT EXISTS customers (
    customer_id BIGINT PRIMARY KEY,
    full_name VARCHAR(200) NOT NULL,
    email VARCHAR(200) NOT NULL UNIQUE,
    region VARCHAR(50) NOT NULL,
    balance NUMERIC(19, 2) NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_customers_email ON customers(email);
