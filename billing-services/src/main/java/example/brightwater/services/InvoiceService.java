package example.brightwater.services;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import example.brightwater.data.InvoiceRepository;

/** Business tier: invoices and payments. */
@Service
public class InvoiceService {

    private static final Logger LOG = LoggerFactory.getLogger(InvoiceService.class);

    private final InvoiceRepository invoices;
    private final PaymentClient payments;

    public InvoiceService(InvoiceRepository invoices, PaymentClient payments) {
        this.invoices = invoices;
        this.payments = payments;
    }

    /**
     * The invoices of a customer. Refused unless the customer asked for is the signed-in customer.
     *
     * @param requestedCustomerId the customer named in the request
     * @param signedInCustomerId the customer taken from the authenticated principal
     */
    public List<Map<String, Object>> list(long requestedCustomerId, long signedInCustomerId, String sortBy) {
        if (requestedCustomerId != signedInCustomerId) {
            throw new NotOwnerException();
        }
        return invoices.forCustomer(signedInCustomerId, sortBy == null ? "period" : sortBy);
    }

    /** Creates the invoices of a period. Customers who already have an invoice for it are skipped. */
    public int createFor(String period) {
        int created = 0;
        for (Map<String, Object> reading : invoices.readingsFor(period)) {
            BigDecimal cubicMetres = (BigDecimal) reading.get("cubic_metres");
            long customerId = ((Number) reading.get("customer_id")).longValue();
            try {
                created += invoices.insert(customerId, period, cubicMetres, TariffCalculator.amount(cubicMetres));
            } catch (RuntimeException e) {
                LOG.error("Invoice for customer {} in {} not created", customerId, period, e);
            }
        }
        return created;
    }

    /**
     * Charges an invoice of the signed-in customer. The invoice is claimed atomically (OPEN to PAYING) before the
     * provider is called, so concurrent requests cannot charge twice; the invoice id is also sent to the provider as
     * the idempotency key.
     */
    public String pay(long invoiceId, long signedInCustomerId, String cardToken) throws Exception {
        PaymentClient.requireValidToken(cardToken);
        Map<String, Object> invoice = invoices.findById(invoiceId);
        if (invoice == null) {
            throw new InvoiceNotFoundException(invoiceId);
        }
        if (customerOf(invoice) != signedInCustomerId) {
            throw new InvoiceNotFoundException(invoiceId);
        }
        if (!invoices.claimForPayment(invoiceId, signedInCustomerId)) {
            throw new IllegalStateException("Invoice is not open for payment.");
        }
        LOG.info("Payment for invoice {} by customer {}", invoiceId, signedInCustomerId);
        String reference;
        try {
            reference = payments.charge(cardToken, (BigDecimal) invoice.get("amount"), idempotencyKey(invoiceId));
        } catch (Exception | Error e) {
            // Retrying is safe: the provider sees the same idempotency key and does not charge again.
            invoices.releasePaymentClaim(invoiceId);
            throw e;
        }
        invoices.markPaid(invoiceId, reference);
        return reference;
    }

    /**
     * The provider's callback, after its signature was verified. The reference and amount must match the charge this
     * application made; a repeated callback for the same charge changes nothing.
     */
    public void confirmed(long invoiceId, String reference, BigDecimal amount) {
        Map<String, Object> invoice = invoices.findById(invoiceId);
        if (invoice == null) {
            throw new CallbackRejectedException("Unknown invoice.", false);
        }
        if (amount == null || ((BigDecimal) invoice.get("amount")).compareTo(amount) != 0) {
            throw new CallbackRejectedException("Amount does not match the invoice.", false);
        }
        String status = (String) invoice.get("status");
        String storedReference = (String) invoice.get("provider_reference");
        if (!"PAID".equals(status) || storedReference == null) {
            // The charge has not been recorded yet (still PAYING, or failed and released): ask the provider to retry.
            throw new CallbackRejectedException("No recorded charge for this invoice yet.", true);
        }
        if (!Objects.equals(storedReference, reference)) {
            throw new CallbackRejectedException("Reference does not match the recorded charge.", false);
        }
        LOG.info("Provider confirmed payment of invoice {}", invoiceId);
    }

    static String idempotencyKey(long invoiceId) {
        return "invoice-" + invoiceId;
    }

    private static long customerOf(Map<String, Object> invoice) {
        return ((Number) invoice.get("customer_id")).longValue();
    }
}
