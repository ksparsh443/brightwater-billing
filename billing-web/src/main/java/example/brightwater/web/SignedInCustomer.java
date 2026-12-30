package example.brightwater.web;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

/** Reads the customer id of the signed-in customer from a claim of the access token. */
@Component
public class SignedInCustomer {

    private final String claim;

    public SignedInCustomer(@Value("${security.customer-id-claim:customer_id}") String claim) {
        this.claim = claim;
    }

    public long idOf(Jwt token) {
        Object value = token == null ? null : token.getClaims().get(claim);
        if (value instanceof Number) {
            return ((Number) value).longValue();
        }
        if (value instanceof String) {
            try {
                return Long.parseLong((String) value);
            } catch (NumberFormatException e) {
                // fall through
            }
        }
        throw new AccessDeniedException("The access token does not identify a customer.");
    }
}
