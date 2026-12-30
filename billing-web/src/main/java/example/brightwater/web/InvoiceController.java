package example.brightwater.web;

import java.util.List;
import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import example.brightwater.services.InvoiceService;

/** Presentation tier: invoices. */
@RestController
@RequestMapping("/api")
public class InvoiceController {

    private final InvoiceService invoices;

    public InvoiceController(InvoiceService invoices) {
        this.invoices = invoices;
    }

    @GetMapping("/customers/{customerId}/invoices")
    public List<Map<String, Object>> list(@PathVariable long customerId,
            @RequestParam(value = "sort", required = false) String sort) {
        return invoices.list(customerId, sort);
    }

    @PostMapping("/invoices/{invoiceId}/pay")
    public String pay(@PathVariable long invoiceId, @RequestParam("cardToken") String cardToken) throws Exception {
        return invoices.pay(invoiceId, cardToken);
    }

    @PostMapping("/payments/callback")
    public void callback(@RequestParam("invoiceId") long invoiceId, @RequestParam("reference") String reference) {
        invoices.confirmed(invoiceId, reference);
    }
}
