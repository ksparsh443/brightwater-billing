package example.brightwater.services;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

/**
 * Business tier: password hashing with salted bcrypt. Hashes left over from the old unsalted scheme (hex SHA-1 or
 * SHA-256) are still accepted so customers can sign in, and {@link #needsRehash} tells the caller to replace them with a
 * bcrypt hash after a successful login.
 */
public final class PasswordHasher {

    private static final int STRENGTH = 12;
    private static final BCryptPasswordEncoder BCRYPT = new BCryptPasswordEncoder(STRENGTH);

    private PasswordHasher() {
    }

    /** A salted bcrypt hash (60 characters). */
    public static String hash(String password) {
        return BCRYPT.encode(password);
    }

    public static boolean matches(String password, String storedHash) {
        if (password == null || storedHash == null) {
            return false;
        }
        String stored = storedHash.trim();
        if (isBcrypt(stored)) {
            return BCRYPT.matches(password, stored);
        }
        String legacy = stored.toLowerCase();
        return constantTimeEquals(legacy, hex("SHA-256", password)) || constantTimeEquals(legacy, hex("SHA-1", password));
    }

    /** True when the stored hash is not bcrypt (or weaker than the current strength) and should be replaced. */
    public static boolean needsRehash(String storedHash) {
        return storedHash == null || !isBcrypt(storedHash.trim()) || BCRYPT.upgradeEncoding(storedHash.trim());
    }

    private static boolean isBcrypt(String hash) {
        return hash.startsWith("$2a$") || hash.startsWith("$2b$") || hash.startsWith("$2y$");
    }

    private static String hex(String algorithm, String password) {
        try {
            return HexFormat.of().formatHex(
                    MessageDigest.getInstance(algorithm).digest(password.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private static boolean constantTimeEquals(String a, String b) {
        return MessageDigest.isEqual(a.getBytes(StandardCharsets.UTF_8), b.getBytes(StandardCharsets.UTF_8));
    }
}
