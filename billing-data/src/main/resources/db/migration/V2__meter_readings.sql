CREATE TABLE meter_readings (
    reading_id    BIGINT AUTO_INCREMENT PRIMARY KEY,
    customer_id   BIGINT        NOT NULL,
    period        CHAR(7)       NOT NULL,
    cubic_metres  DECIMAL(10,2) NOT NULL,
    FOREIGN KEY (customer_id) REFERENCES customers (customer_id)
);
