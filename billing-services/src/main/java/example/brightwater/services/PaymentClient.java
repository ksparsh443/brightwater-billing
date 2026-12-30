package example.brightwater.services;

import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

/** Business tier: the payment provider. TLS with the default certificate checks, and a timeout on every call. */
@Component
public class PaymentClient {

    private static final Duration TIMEOUT = Duration.ofSeconds(5);
    /** Card tokens issued by the provider: letters, digits, '_' and '-'. */
    private static final Pattern TOKEN = Pattern.compile("[A-Za-z0-9_-]{8,128}");
    private static final int MAX_REFERENCE_LENGTH = 64;

    private final ObjectMapper json = JsonMapper.builder().build();
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(TIMEOUT).build();

    @Value("${payments.url}")
    private String url;

    @Value("${payments.api-key}")
    private String apiKey;

    public static void requireValidToken(String cardToken) {
        if (cardToken == null || !TOKEN.matcher(cardToken).matches()) {
            throw new IllegalArgumentException("Invalid card token.");
        }
    }

    /** The JSON body of a charge, built with a JSON library so no value can add or change fields. */
    String chargeBody(String cardToken, BigDecimal amount) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("token", cardToken);
        body.put("amount", amount);
        return json.writeValueAsString(body);
    }

    public String charge(String cardToken, BigDecimal amount, String idempotencyKey) throws Exception {
        requireValidToken(cardToken);
        HttpRequest request = HttpRequest.newBuilder(URI.create(url + "/v1/charges")).timeout(TIMEOUT)
                .header("Authorization", "Bearer " + apiKey)
                .header("Idempotency-Key", idempotencyKey)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(chargeBody(cardToken, amount))).build();
        HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() / 100 != 2) {
            throw new IllegalStateException("Payment provider refused the charge: HTTP " + response.statusCode());
        }
        String reference = response.body().trim();
        if (reference.isEmpty() || reference.length() > MAX_REFERENCE_LENGTH) {
            throw new IllegalStateException("Payment provider returned an unexpected reference.");
        }
        return reference;
    }
}
