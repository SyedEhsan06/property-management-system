package com.pms.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.HexFormat;

/**
 * Local password hashing for the SQLite user table.
 * Uses SHA-256 with a random per-user salt - no plaintext passwords are stored.
 */
public final class PasswordUtils {

    private PasswordUtils() {
    }

    private static final SecureRandom RANDOM = new SecureRandom();

    /** Creates a random salt (hex string). */
    public static String generateSalt() {
        byte[] salt = new byte[16];
        RANDOM.nextBytes(salt);
        return HexFormat.of().formatHex(salt);
    }

    /** Hashes password + salt using SHA-256 and returns a hex string. */
    public static String hash(String password, String salt) {
        if (password == null) {
            throw new IllegalArgumentException("Password cannot be null");
        }
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] input = (salt + ":" + password).getBytes(StandardCharsets.UTF_8);
            byte[] output = digest.digest(input);
            return HexFormat.of().formatHex(output);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is not available on this JVM", e);
        }
    }

    /** Constant-time comparison so timing cannot reveal the correct hash. */
    public static boolean verify(String password, String salt, String expectedHash) {
        if (password == null || salt == null || expectedHash == null) {
            return false;
        }
        String actual = hash(password, salt);
        return MessageDigest.isEqual(
                actual.getBytes(StandardCharsets.UTF_8),
                expectedHash.getBytes(StandardCharsets.UTF_8));
    }
}
