package example.brightwater.services;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Checks the signature of a payment provider callback: hex HMAC-SHA256 of "{timestamp}.{raw body}" with the shared
 * secret from the environment. Old timestamps are refused to stop replays. With no secret configured every callback is
 * refused.
 */
@Component
public class CallbackVerifier {

    static final Duration TOLERANCE = Duration.ofMinutes(5);

    private final byte[] secret;
    private final Clock clock;

    @Autowired
    public CallbackVerifier(@Value("${payments.callback-secret:}") String secret) {
        this(secret, Clock.systemUTC());
    }

    CallbackVerifier(String secret, Clock clock) {
        this.secret = secret == null ? new byte[0] : secret.getBytes(StandardCharsets.UTF_8);
        this.clock = clock;
    }

    public void verify(String timestamp, String signature, String body) {
        if (secret.length == 0) {
            throw new CallbackRejectedException("Callback secret is not configured.", false);
        }
        if (timestamp == null || signature == null || body == null) {
            throw new CallbackRejectedException("Missing signature.", false);
        }
        long seconds;
        try {
            seconds = Long.parseLong(timestamp);
        } catch (NumberFormatException e) {
            throw new CallbackRejectedException("Bad timestamp.", false);
        }
        Duration age = Duration.between(Instant.ofEpochSecond(seconds), clock.instant()).abs();
        if (age.compareTo(TOLERANCE) > 0) {
            throw new CallbackRejectedException("Stale callback.", false);
        }
        byte[] expected = sign(timestamp + "." + body).getBytes(StandardCharsets.US_ASCII);
        byte[] given = signature.trim().toLowerCase().getBytes(StandardCharsets.US_ASCII);
        if (!MessageDigest.isEqual(expected, given)) {
            throw new CallbackRejectedException("Bad signature.", false);
        }
    }

    String sign(String payload) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret, "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(payload.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
