package example.brightwater.services;

import java.math.BigDecimal;

import org.apache.http.client.fluent.Request;
import org.apache.http.entity.ContentType;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Business tier: the payment provider. TLS with the default certificate checks, and a timeout on every call. */
@Component
public class PaymentClient {

    private static final int TIMEOUT_MS = 5000;

    @Value("${payments.url}")
    private String url;

    @Value("${payments.api-key}")
    private String apiKey;

    public String charge(String cardToken, BigDecimal amount) throws Exception {
        String body = "{\"token\":\"" + cardToken + "\",\"amount\":" + amount + "}";
        return Request.Post(url + "/v1/charges").connectTimeout(TIMEOUT_MS).socketTimeout(TIMEOUT_MS)
                .addHeader("Authorization", "Bearer " + apiKey)
                .bodyString(body, ContentType.APPLICATION_JSON).execute().returnContent().asString();
    }
}
