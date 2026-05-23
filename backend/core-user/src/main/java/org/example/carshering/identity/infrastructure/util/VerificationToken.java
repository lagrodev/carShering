package org.example.carshering.identity.infrastructure.util;

import lombok.experimental.UtilityClass;

import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;

@UtilityClass
public class VerificationToken {

    private static final int DEFAULT_VERIFICATION_BYTES = 32;
    private final SecureRandom secureRandom;
    private final Base64.Encoder base64Encoder = Base64.getUrlEncoder().withoutPadding();
    private static final int DEFAULT_REFRESH_BYTES = 16;

    static {
        try {
            secureRandom = SecureRandom.getInstanceStrong();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException(e + "Failed to initialize SecureRandom instance");
        }
    }

    public String generateSecretString() {
        return generateToken(DEFAULT_VERIFICATION_BYTES);
    }

    public String generateRefreshToken() {
        return generateToken(DEFAULT_REFRESH_BYTES);
    }

    private static String generateToken(int byteLength) {
        byte[] randomBytes = new byte[byteLength];
        secureRandom.nextBytes(randomBytes);
        return base64Encoder.encodeToString(randomBytes);
    }
}
