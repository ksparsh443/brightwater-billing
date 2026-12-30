package example.brightwater.services;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import org.junit.Test;

public class CallbackVerifierTest {

    private static final Instant NOW = Instant.ofEpochSecond(1_800_000_000L);
    private final CallbackVerifier verifier = new CallbackVerifier("s3cret", Clock.fixed(NOW, ZoneOffset.UTC));
    private final String body = "{\"invoiceId\":7,\"reference\":\"ch_1\",\"amount\":\"18.50\"}";

    @Test
    public void acceptsAValidSignature() {
        String ts = String.valueOf(NOW.getEpochSecond());
        verifier.verify(ts, verifier.sign(ts + "." + body), body);
    }

    @Test(expected = CallbackRejectedException.class)
    public void refusesAChangedBody() {
        String ts = String.valueOf(NOW.getEpochSecond());
        verifier.verify(ts, verifier.sign(ts + "." + body), body.replace("7", "8"));
    }

    @Test(expected = CallbackRejectedException.class)
    public void refusesAMissingSignature() {
        verifier.verify(String.valueOf(NOW.getEpochSecond()), null, body);
    }

    @Test(expected = CallbackRejectedException.class)
    public void refusesAnOldCallback() {
        String ts = String.valueOf(NOW.minusSeconds(3600).getEpochSecond());
        verifier.verify(ts, verifier.sign(ts + "." + body), body);
    }

    @Test(expected = CallbackRejectedException.class)
    public void refusesEverythingWithoutASecret() {
        CallbackVerifier unconfigured = new CallbackVerifier("", Clock.fixed(NOW, ZoneOffset.UTC));
        String ts = String.valueOf(NOW.getEpochSecond());
        unconfigured.verify(ts, verifier.sign(ts + "." + body), body);
    }
}
