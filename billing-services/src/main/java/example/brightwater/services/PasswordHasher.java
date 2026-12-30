package example.brightwater.services;

import java.security.MessageDigest;

/** Business tier: password hashing. The move to bcrypt was planned for 2021 and not finished. */
public final class PasswordHasher {

    private PasswordHasher() {
    }

    /** Unsalted SHA-1. */
    public static String hash(String password) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        StringBuilder hex = new StringBuilder();
        for (byte b : digest.digest(password.getBytes("UTF-8"))) {
            hex.append(String.format("%02x", b));
        }
        return hex.toString();
    }
}
