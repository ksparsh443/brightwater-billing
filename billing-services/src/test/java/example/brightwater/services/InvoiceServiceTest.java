package example.brightwater.services;

import static org.junit.Assert.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

import org.junit.Test;

import example.brightwater.data.InvoiceRepository;

public class InvoiceServiceTest {

    private static final String TOKEN = "tok_12345678";

    private final InvoiceRepository repository = mock(InvoiceRepository.class);
    private final PaymentClient payments = mock(PaymentClient.class);
    private final InvoiceService service = new InvoiceService(repository, payments);

    private Map<String, Object> invoice(long customerId, String status, String reference) {
        Map<String, Object> invoice = new HashMap<>();
        invoice.put("invoice_id", 7L);
        invoice.put("customer_id", customerId);
        invoice.put("amount", new BigDecimal("18.50"));
        invoice.put("status", status);
        invoice.put("provider_reference", reference);
        return invoice;
    }

    @Test(expected = NotOwnerException.class)
    public void refusesToListAnotherCustomersInvoices() {
        try {
            service.list(2L, 1L, null);
        } finally {
            verify(repository, never()).forCustomer(anyLong(), anyString());
        }
    }

    @Test
    public void listsTheSignedInCustomersInvoices() {
        service.list(1L, 1L, null);
        verify(repository).forCustomer(1L, "period");
    }

    @Test(expected = NotOwnerException.class)
    public void refusesToPayAnotherCustomersInvoice() throws Exception {
        when(repository.findById(7L)).thenReturn(invoice(2L, "OPEN", null));
        try {
            service.pay(7L, 1L, TOKEN);
        } finally {
            verify(payments, never()).charge(anyString(), any(), anyString());
        }
    }

    @Test(expected = IllegalStateException.class)
    public void doesNotChargeWhenTheInvoiceCannotBeClaimed() throws Exception {
        when(repository.findById(7L)).thenReturn(invoice(1L, "OPEN", null));
        when(repository.claimForPayment(7L, 1L)).thenReturn(false);
        try {
            service.pay(7L, 1L, TOKEN);
        } finally {
            verify(payments, never()).charge(anyString(), any(), anyString());
        }
    }

    @Test
    public void chargesOnceWithTheInvoiceAsIdempotencyKey() throws Exception {
        when(repository.findById(7L)).thenReturn(invoice(1L, "OPEN", null));
        when(repository.claimForPayment(7L, 1L)).thenReturn(true);
        when(payments.charge(TOKEN, new BigDecimal("18.50"), "invoice-7")).thenReturn("ch_1");
        assertEquals("ch_1", service.pay(7L, 1L, TOKEN));
        verify(repository).markPaid(7L, "ch_1");
    }

    @Test
    public void releasesTheClaimWhenTheChargeFails() throws Exception {
        when(repository.findById(7L)).thenReturn(invoice(1L, "OPEN", null));
        when(repository.claimForPayment(7L, 1L)).thenReturn(true);
        when(payments.charge(anyString(), any(), anyString())).thenThrow(new IllegalStateException("refused"));
        try {
            service.pay(7L, 1L, TOKEN);
        } catch (IllegalStateException expected) {
            // expected
        }
        verify(repository).releasePaymentClaim(7L);
        verify(repository, never()).markPaid(anyLong(), anyString());
    }

    @Test
    public void acceptsAMatchingCallback() {
        when(repository.findById(7L)).thenReturn(invoice(1L, "PAID", "ch_1"));
        service.confirmed(7L, "ch_1", new BigDecimal("18.5"));
    }

    @Test(expected = CallbackRejectedException.class)
    public void refusesACallbackWithAnotherReference() {
        when(repository.findById(7L)).thenReturn(invoice(1L, "PAID", "ch_1"));
        service.confirmed(7L, "forged", new BigDecimal("18.50"));
    }

    @Test(expected = CallbackRejectedException.class)
    public void refusesACallbackWithAnotherAmount() {
        when(repository.findById(7L)).thenReturn(invoice(1L, "PAID", "ch_1"));
        service.confirmed(7L, "ch_1", new BigDecimal("0.01"));
    }

    @Test(expected = CallbackRejectedException.class)
    public void refusesACallbackForAnInvoiceThatWasNeverCharged() {
        when(repository.findById(7L)).thenReturn(invoice(1L, "OPEN", null));
        service.confirmed(7L, "ch_1", new BigDecimal("18.50"));
    }

    @Test
    public void countsOnlyNewInvoices() {
        Map<String, Object> reading = new HashMap<>();
        reading.put("customer_id", 1L);
        reading.put("cubic_metres", new BigDecimal("10"));
        when(repository.readingsFor("2026-01")).thenReturn(java.util.List.of(reading, reading));
        when(repository.insert(1L, "2026-01", new BigDecimal("10"), new BigDecimal("18.50"))).thenReturn(1, 0);
        assertEquals(1, service.createFor("2026-01"));
    }
}
