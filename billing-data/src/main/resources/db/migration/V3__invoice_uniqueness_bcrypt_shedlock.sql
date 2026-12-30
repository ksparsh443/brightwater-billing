-- MySQL 8.0

-- Exactly one invoice per customer per month. Duplicate OPEN invoices left by earlier double runs are removed first,
-- keeping a paid one if there is one, otherwise the oldest. If a customer has two paid invoices for the same period this
-- migration fails on the unique key: those need a refund and a manual clean-up before it can run.
DELETE d FROM invoices d
    JOIN invoices k
      ON k.customer_id = d.customer_id
     AND k.period = d.period
     AND k.invoice_id <> d.invoice_id
 WHERE d.status = 'OPEN'
   AND (k.status <> 'OPEN' OR k.invoice_id < d.invoice_id);

ALTER TABLE invoices ADD CONSTRAINT uq_invoices_customer_period UNIQUE (customer_id, period);

-- Salted bcrypt hashes (60 characters); room for a future algorithm.
ALTER TABLE customers MODIFY password_hash VARCHAR(100) NOT NULL;

-- Lock table for scheduled jobs (ShedLock), so the invoice run happens on one server only.
CREATE TABLE shedlock (
    name        VARCHAR(64)  NOT NULL PRIMARY KEY,
    lock_until  TIMESTAMP(3) NOT NULL,
    locked_at   TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    locked_by   VARCHAR(255) NOT NULL
);
