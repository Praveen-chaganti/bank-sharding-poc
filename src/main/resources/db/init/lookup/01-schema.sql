CREATE TABLE IF NOT EXISTS customer_shard_lookup (
    customer_id BIGINT PRIMARY KEY,
    region VARCHAR(50) NOT NULL,
    shard_id INT NOT NULL,
    shard_key VARCHAR(100) NOT NULL,
    status VARCHAR(30) NOT NULL
);

CREATE TABLE IF NOT EXISTS customer_email_lookup (
    email VARCHAR(200) PRIMARY KEY,
    customer_id BIGINT NOT NULL
);
