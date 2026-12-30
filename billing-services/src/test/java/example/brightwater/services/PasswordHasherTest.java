package example.brightwater.services;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class PasswordHasherTest {

    @Test
    public void saltsEveryHash() {
        assertNotEquals(PasswordHasher.hash("sample"), PasswordHasher.hash("sample"));
    }

    @Test
    public void producesBcryptThatFitsTheColumn() {
        String hash = PasswordHasher.hash("sample");
        assertTrue(hash.startsWith("$2"));
        assertTrue(hash.length() <= 100);
        assertFalse(PasswordHasher.needsRehash(hash));
    }

    @Test
    public void matchesOnlyTheRightPassword() {
        String hash = PasswordHasher.hash("sample");
        assertTrue(PasswordHasher.matches("sample", hash));
        assertFalse(PasswordHasher.matches("Sample", hash));
    }

    @Test
    public void acceptsALegacySha256HashButAsksForARehash() {
        String legacy = "af2bdbe1aa9b6ec1e2ade1d694f41fc71a831d0268e9891562113d8a62add1bf"; // SHA-256 of "sample"
        assertTrue(PasswordHasher.matches("sample", legacy));
        assertFalse(PasswordHasher.matches("other", legacy));
        assertTrue(PasswordHasher.needsRehash(legacy));
    }
}
