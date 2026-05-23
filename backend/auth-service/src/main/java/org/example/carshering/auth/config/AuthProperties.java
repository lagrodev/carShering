package org.example.carshering.auth.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "auth")
public record AuthProperties(Jwt jwt) {

    public record Jwt(
            Duration accessTokenTtl,
            Duration idTokenTtl,
            Duration refreshTokenTtl,
            String issuer,
            String audience,
            String privateKey,
            String publicKey
    ) {
        public Duration accessTokenTtlOrDefault() {
            return accessTokenTtl != null ? accessTokenTtl : Duration.ofMinutes(15);
        }

        public Duration idTokenTtlOrDefault() {
            return idTokenTtl != null ? idTokenTtl : Duration.ofHours(1);
        }

        public Duration refreshTokenTtlOrDefault() {
            return refreshTokenTtl != null ? refreshTokenTtl : Duration.ofDays(30);
        }

        public String issuerOrDefault() {
            return issuer != null ? issuer : "http://localhost:8081";
        }

        public String audienceOrDefault() {
            return audience != null ? audience : "carsharing-app";
        }
    }
}
