-- MySQL 5.7
CREATE TABLE customers (
    customer_id    BIGINT AUTO_INCREMENT PRIMARY KEY,
    full_name      VARCHAR(200) NOT NULL,
    email          VARCHAR(200) NOT NULL UNIQUE,
    address        VARCHAR(400) NOT NULL,
    password_hash  CHAR(40)     NOT NULL
);

CREATE TABLE invoices (
    invoice_id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    customer_id         BIGINT        NOT NULL,
    period              CHAR(7)       NOT NULL,
    cubic_metres        DECIMAL(10,2) NOT NULL,
    amount              DECIMAL(10,2) NOT NULL,
    status              VARCHAR(10)   NOT NULL,
    provider_reference  VARCHAR(64)   NULL,
    FOREIGN KEY (customer_id) REFERENCES customers (customer_id)
);
