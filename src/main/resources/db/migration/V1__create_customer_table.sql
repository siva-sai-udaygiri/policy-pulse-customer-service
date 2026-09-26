CREATE TABLE customer (
                          id BIGSERIAL PRIMARY KEY,
                          customer_number VARCHAR(50) NOT NULL UNIQUE,
                          first_name VARCHAR(100) NOT NULL,
                          last_name VARCHAR(100) NOT NULL,
                          email VARCHAR(255) NOT NULL UNIQUE,
                          phone_number VARCHAR(30),
                          status VARCHAR(20) NOT NULL,
                          created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                          updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                          version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX idx_customer_status
    ON customer(status);

CREATE INDEX idx_customer_last_name
    ON customer(last_name);