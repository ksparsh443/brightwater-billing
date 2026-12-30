package example.brightwater.services;

/** The invoice does not exist. */
public class InvoiceNotFoundException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public InvoiceNotFoundException(long invoiceId) {
        super("Invoice " + invoiceId + " not found.");
    }
}
