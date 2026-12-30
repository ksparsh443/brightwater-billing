package example.brightwater.web;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import example.brightwater.services.CallbackRejectedException;
import example.brightwater.services.CallbackVerifier;
import example.brightwater.services.InvoiceNotFoundException;
import example.brightwater.services.InvoiceService;
import example.brightwater.services.NotOwnerException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

/** Presentation tier: invoices. */
@RestController
@RequestMapping("/api")
public class InvoiceController {

    static final String SIGNATURE_HEADER = "X-Signature";
    static final String TIMESTAMP_HEADER = "X-Signature-Timestamp";

    private final ObjectMapper json = JsonMapper.builder().build();
    private final InvoiceService invoices;
    private final CallbackVerifier callbackVerifier;
    private final SignedInCustomer signedInCustomer;

    public InvoiceController(InvoiceService invoices, CallbackVerifier callbackVerifier,
            SignedInCustomer signedInCustomer) {
        this.invoices = invoices;
        this.callbackVerifier = callbackVerifier;
        this.signedInCustomer = signedInCustomer;
    }

    @GetMapping("/customers/{customerId}/invoices")
    public List<Map<String, Object>> list(@PathVariable long customerId,
            @RequestParam(value = "sort", required = false) String sort, @AuthenticationPrincipal Jwt token) {
        return invoices.list(customerId, signedInCustomer.idOf(token), sort);
    }

    @PostMapping("/invoices/{invoiceId}/pay")
    public String pay(@PathVariable long invoiceId, @RequestParam("cardToken") String cardToken,
            @AuthenticationPrincipal Jwt token) throws Exception {
        return invoices.pay(invoiceId, signedInCustomer.idOf(token), cardToken);
    }

    /**
     * The provider's callback: JSON {"invoiceId": .., "reference": "..", "amount": ".."} signed with HMAC-SHA256 over
     * "{X-Signature-Timestamp}.{body}".
     */
    @PostMapping("/payments/callback")
    public ResponseEntity<Void> callback(@RequestBody String body,
            @RequestHeader(value = SIGNATURE_HEADER, required = false) String signature,
            @RequestHeader(value = TIMESTAMP_HEADER, required = false) String timestamp) {
        callbackVerifier.verify(timestamp, signature, body);
        JsonNode payload;
        try {
            payload = json.readTree(body);
        } catch (RuntimeException e) {
            throw new CallbackRejectedException("Malformed callback.", false);
        }
        JsonNode invoiceId = payload.get("invoiceId");
        JsonNode reference = payload.get("reference");
        JsonNode amount = payload.get("amount");
        if (invoiceId == null || !invoiceId.canConvertToLong() || reference == null || !reference.isString()
                || amount == null || !(amount.isNumber() || amount.isString())) {
            throw new CallbackRejectedException("Malformed callback.", false);
        }
        BigDecimal paid;
        try {
            paid = new BigDecimal(amount.asString());
        } catch (NumberFormatException e) {
            throw new CallbackRejectedException("Malformed callback.", false);
        }
        invoices.confirmed(invoiceId.asLong(), reference.asString(), paid);
        return ResponseEntity.noContent().build();
    }

    @ExceptionHandler(NotOwnerException.class)
    public ResponseEntity<String> notOwner(NotOwnerException e) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(e.getMessage());
    }

    @ExceptionHandler(InvoiceNotFoundException.class)
    public ResponseEntity<String> notFound(InvoiceNotFoundException e) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(e.getMessage());
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<String> conflict(IllegalStateException e) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body("The request could not be completed.");
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<String> badRequest(IllegalArgumentException e) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
    }

    @ExceptionHandler(CallbackRejectedException.class)
    public ResponseEntity<String> callbackRejected(CallbackRejectedException e) {
        return ResponseEntity.status(e.isRetryable() ? HttpStatus.CONFLICT : HttpStatus.BAD_REQUEST).body(e.getMessage());
    }
}
