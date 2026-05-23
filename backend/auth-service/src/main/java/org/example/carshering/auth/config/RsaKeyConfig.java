package org.example.carshering.auth.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.NoSuchAlgorithmException;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;

@Slf4j
@Configuration
@EnableConfigurationProperties(AuthProperties.class)
public class RsaKeyConfig {

    @Bean
    public KeyPair rsaKeyPair(AuthProperties props) {
        String privateKeyPem = props.jwt() != null ? props.jwt().privateKey() : null;
        String publicKeyPem  = props.jwt() != null ? props.jwt().publicKey()  : null;

        if (privateKeyPem != null && !privateKeyPem.isBlank()
                && publicKeyPem != null && !publicKeyPem.isBlank()) {
            log.info("Loading RSA key pair from configuration");
            return loadFromPem(privateKeyPem, publicKeyPem);
        }

        // Dev-mode: generate ephemeral key pair (tokens invalidate on restart)
        log.warn("RSA keys not configured — generating ephemeral 2048-bit key pair. " +
                 "Set auth.jwt.private-key and auth.jwt.public-key for production.");
        return generateKeyPair();
    }

    @Bean
    public RSAPrivateKey rsaPrivateKey(KeyPair keyPair) {
        return (RSAPrivateKey) keyPair.getPrivate();
    }

    @Bean
    public RSAPublicKey rsaPublicKey(KeyPair keyPair) {
        return (RSAPublicKey) keyPair.getPublic();
    }

    // -------------------------------------------------------------------------

    private KeyPair generateKeyPair() {
        try {
            KeyPairGenerator kpg = KeyPairGenerator.getInstance("RSA");
            kpg.initialize(2048);
            return kpg.generateKeyPair();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("RSA algorithm not available", e);
        }
    }

    private KeyPair loadFromPem(String privateKeyPem, String publicKeyPem) {
        try {
            KeyFactory kf = KeyFactory.getInstance("RSA");

            byte[] privateBytes = decodePem(privateKeyPem, "PRIVATE KEY");
            var privateKey = kf.generatePrivate(new PKCS8EncodedKeySpec(privateBytes));

            byte[] publicBytes = decodePem(publicKeyPem, "PUBLIC KEY");
            var publicKey = kf.generatePublic(new X509EncodedKeySpec(publicBytes));

            return new KeyPair(publicKey, privateKey);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to load RSA key pair from PEM", e);
        }
    }

    private byte[] decodePem(String pem, String label) {
        String base64 = pem
                .replace("-----BEGIN " + label + "-----", "")
                .replace("-----END " + label + "-----", "")
                .replaceAll("\\s+", "");
        return Base64.getDecoder().decode(base64);
    }
}
