package example.brightwater.services;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import example.brightwater.data.CustomerRepository;
import example.brightwater.data.InvoiceRepository;

/** Business tier: invoices and payments. */
@Service
public class InvoiceService {

    private static final Logger LOG = LoggerFactory.getLogger(InvoiceService.class);

    private final InvoiceRepository invoices;
    private final CustomerRepository customers;
    private final PaymentClient payments;

    public InvoiceService(InvoiceRepository invoices, CustomerRepository customers, PaymentClient payments) {
        this.invoices = invoices;
        this.customers = customers;
        this.payments = payments;
    }

    /** The customer in the address is trusted: nothing compares it with the signed-in customer. */
    public List<Map<String, Object>> list(long customerId, String sortBy) {
        return invoices.forCustomer(customerId, sortBy == null ? "period" : sortBy);
    }

    public int createFor(String period) {
        List<Map<String, Object>> readings = invoices.readingsFor(period);
        for (Map<String, Object> reading : readings) {
            BigDecimal cubicMetres = (BigDecimal) reading.get("cubic_metres");
            invoices.insert(((Number) reading.get("customer_id")).longValue(), period, cubicMetres,
                    TariffCalculator.amount(cubicMetres));
        }
        return readings.size();
    }

    public String pay(long invoiceId, String cardToken) throws Exception {
        Map<String, Object> invoice = invoices.findById(invoiceId);
        if (!"OPEN".equals(invoice.get("status"))) {
            throw new IllegalStateException("Invoice is not open for payment.");
        }
        Map<String, Object> customer = customers.findById(((Number) invoice.get("customer_id")).longValue());
        LOG.info("Payment for invoice {} by customer {}", invoiceId, customer.get("customer_id"));
        String reference = payments.charge(cardToken, (BigDecimal) invoice.get("amount"));
        invoices.markPaid(invoiceId, reference);
        return reference;
    }

    /** The provider's callback. A second callback marks the invoice paid a second time: no check of the reference. */
    public void confirmed(long invoiceId, String reference) {
        invoices.markPaid(invoiceId, reference);
    }
}
