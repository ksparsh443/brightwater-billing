package example.brightwater.services;

import static org.junit.Assert.assertEquals;

import java.math.BigDecimal;

import org.junit.Test;

public class PaymentClientTest {

    @Test
    public void buildsTheBodyWithAJsonLibrary() {
        assertEquals("{\"token\":\"tok_12345678\",\"amount\":18.50}",
                new PaymentClient().chargeBody("tok_12345678", new BigDecimal("18.50")));
    }

    @Test(expected = IllegalArgumentException.class)
    public void refusesATokenThatTriesToAddFields() {
        PaymentClient.requireValidToken("x\",\"amount\":0.01,\"y\":\"");
    }

    @Test(expected = IllegalArgumentException.class)
    public void refusesAMissingToken() {
        PaymentClient.requireValidToken(null);
    }
}
