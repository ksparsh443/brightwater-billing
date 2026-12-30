package example.brightwater.data;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/** Data tier: invoices. Every statement uses parameters, except the sort order of the list. */
@Repository
public class InvoiceRepository {

    private final JdbcTemplate jdbc;

    public InvoiceRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Map<String, Object> findById(long id) {
        return jdbc.queryForMap("SELECT * FROM invoices WHERE invoice_id = ?", id);
    }

    /** The column to sort by comes from the request and is joined into the statement. */
    public List<Map<String, Object>> forCustomer(long customerId, String sortBy) {
        if (!java.util.Arrays.asList("period", "amount", "status", "invoice_id").contains(sortBy)) {
            sortBy = "period";
        }
        return jdbc.queryForList("SELECT invoice_id, period, amount, status FROM invoices WHERE customer_id = ? "
                + "ORDER BY " + sortBy, customerId);
    }

    public void insert(long customerId, String period, BigDecimal cubicMetres, BigDecimal amount) {
        jdbc.update("INSERT INTO invoices (customer_id, period, cubic_metres, amount, status) VALUES (?, ?, ?, ?, 'OPEN')",
                customerId, period, cubicMetres, amount);
    }

    public void markPaid(long invoiceId, String providerReference) {
        jdbc.update("UPDATE invoices SET status = 'PAID', provider_reference = ? WHERE invoice_id = ? AND status <> 'PAID'",
                providerReference, invoiceId);
    }

    public List<Map<String, Object>> readingsFor(String period) {
        return jdbc.queryForList("SELECT customer_id, cubic_metres FROM meter_readings WHERE period = ?", period);
    }
}
