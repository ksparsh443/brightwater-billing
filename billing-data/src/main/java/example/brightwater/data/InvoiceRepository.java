package example.brightwater.data;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/** Data tier: invoices. Every statement uses parameters; the sort column is checked against a fixed list. */
@Repository
public class InvoiceRepository {

    private static final List<String> SORT_COLUMNS = Arrays.asList("period", "amount", "status", "invoice_id");

    private final JdbcTemplate jdbc;

    public InvoiceRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** The invoice, or null when there is none with this id. */
    public Map<String, Object> findById(long id) {
        List<Map<String, Object>> rows = jdbc.queryForList("SELECT * FROM invoices WHERE invoice_id = ?", id);
        return rows.isEmpty() ? null : rows.get(0);
    }

    public List<Map<String, Object>> forCustomer(long customerId, String sortBy) {
        if (!SORT_COLUMNS.contains(sortBy)) {
            sortBy = "period";
        }
        return jdbc.queryForList("SELECT invoice_id, period, amount, status FROM invoices WHERE customer_id = ? "
                + "ORDER BY " + sortBy, customerId);
    }

    /**
     * Adds the invoice unless the customer already has one for the period (unique key on customer_id, period).
     *
     * @return 1 when an invoice was created, 0 when one already existed
     */
    public int insert(long customerId, String period, BigDecimal cubicMetres, BigDecimal amount) {
        return jdbc.update("INSERT IGNORE INTO invoices (customer_id, period, cubic_metres, amount, status) "
                + "VALUES (?, ?, ?, ?, 'OPEN')", customerId, period, cubicMetres, amount);
    }

    /**
     * Atomically moves an open invoice owned by the customer to PAYING, so only one payment can be in flight.
     *
     * @return true when this call claimed the invoice
     */
    public boolean claimForPayment(long invoiceId, long customerId) {
        return jdbc.update("UPDATE invoices SET status = 'PAYING' WHERE invoice_id = ? AND customer_id = ? "
                + "AND status = 'OPEN'", invoiceId, customerId) == 1;
    }

    /** Gives an invoice back after a failed charge, so the customer can try again. */
    public void releasePaymentClaim(long invoiceId) {
        jdbc.update("UPDATE invoices SET status = 'OPEN' WHERE invoice_id = ? AND status = 'PAYING'", invoiceId);
    }

    /** Records the charge of an invoice this process claimed. */
    public boolean markPaid(long invoiceId, String providerReference) {
        return jdbc.update("UPDATE invoices SET status = 'PAID', provider_reference = ? WHERE invoice_id = ? "
                + "AND status = 'PAYING'", providerReference, invoiceId) == 1;
    }

    public List<Map<String, Object>> readingsFor(String period) {
        return jdbc.queryForList("SELECT customer_id, cubic_metres FROM meter_readings WHERE period = ?", period);
    }
}
