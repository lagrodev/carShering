package org.example.carshering.auth.token.impl;

import lombok.RequiredArgsConstructor;
import org.example.carshering.auth.config.AuthProperties;
import org.example.carshering.auth.token.RefreshTokenRepository;
import org.example.carshering.auth.token.RefreshTokenService;
import org.example.carshering.auth.token.entity.RefreshToken;
import org.example.carshering.common.exceptions.custom.InvalidTokenException;
import org.example.carshering.common.exceptions.custom.NotFoundException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;

@Service
@RequiredArgsConstructor
public class RefreshTokenServiceImpl implements RefreshTokenService {

    private static final int TOKEN_BYTES = 16;
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final RefreshTokenRepository refreshTokenRepository;
    private final AuthProperties authProperties;

    @Override
    @Transactional
    public String create(Long userId) {
        String token = generateToken();
        RefreshToken refreshToken = RefreshToken.builder()
                .tokenHash(token)
                .userId(userId)
                .expiryDate(Instant.now().plus(authProperties.jwt().refreshTokenTtlOrDefault()))
                .build();
        refreshTokenRepository.save(refreshToken);
        return token;
    }

    @Override
    @Transactional
    public Long rotate(String token) {
        RefreshToken refreshToken = refreshTokenRepository.findByTokenHash(token)
                .orElseThrow(() -> new NotFoundException("Refresh token not found"));

        if (refreshToken.isRevoked()) {
            throw new InvalidTokenException("Refresh token has been revoked");
        }
        if (refreshToken.isExpired()) {
            throw new InvalidTokenException("Refresh token has expired");
        }

        refreshToken.setRevoked(true);
        refreshToken.setRevokedAt(Instant.now());
        refreshTokenRepository.save(refreshToken);
        return refreshToken.getUserId();
    }

    @Override
    @Transactional
    public void invalidateToken(String token) {
        RefreshToken refreshToken = refreshTokenRepository.findByTokenHash(token)
                .orElseThrow(() -> new NotFoundException("Refresh token not found"));
        if (!refreshToken.isRevoked()) {
            refreshToken.setRevoked(true);
            refreshToken.setRevokedAt(Instant.now());
            refreshTokenRepository.save(refreshToken);
        }
    }

    @Override
    @Transactional
    public void invalidateAll(Long userId) {
        refreshTokenRepository.revokeAllByUserId(userId, Instant.now());
    }

    @Scheduled(cron = "0 0 * * * *")
    @Transactional
    public void deleteExpiredTokens() {
        Instant now = Instant.now();
        refreshTokenRepository.deleteAllByRevokedAtBefore(now.minusSeconds(30L * 24 * 60 * 60));
        refreshTokenRepository.deleteAllByExpiryDateBeforeAndRevokedFalse(now);
    }

    private String generateToken() {
        byte[] bytes = new byte[TOKEN_BYTES];
        SECURE_RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
