package org.example.carshering.auth.jwks;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.security.interfaces.RSAPublicKey;
import java.util.Arrays;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Exposes the RSA public key as a JSON Web Key Set (JWKS).
 *
 * Endpoint: GET /.well-known/jwks.json
 *
 * Clients (other services, API gateways, frontend) can fetch the public key
 * and verify our RS256 tokens without sharing a secret.
 *
 * Spec: RFC 7517 – JSON Web Key (JWK)
 */
@RestController
@RequiredArgsConstructor
public class JwksController {

    private final RSAPublicKey rsaPublicKey;

    @GetMapping("/.well-known/jwks.json")
    public Map<String, Object> jwks() {
        Map<String, Object> key = new LinkedHashMap<>();
        key.put("kty", "RSA");
        key.put("use", "sig");
        key.put("alg", "RS256");
        key.put("kid", "auth-rsa-key-1");
        key.put("n", encodeUnsigned(rsaPublicKey.getModulus().toByteArray()));
        key.put("e", encodeUnsigned(rsaPublicKey.getPublicExponent().toByteArray()));

        return Map.of("keys", List.of(key));
    }

    // RSA JWK requires unsigned big-endian byte arrays.
    // BigInteger.toByteArray() may add a leading 0x00 sign byte — strip it.
    private String encodeUnsigned(byte[] bytes) {
        if (bytes.length > 1 && bytes[0] == 0x00) {
            bytes = Arrays.copyOfRange(bytes, 1, bytes.length);
        }
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
