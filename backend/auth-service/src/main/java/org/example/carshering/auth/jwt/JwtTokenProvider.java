package org.example.carshering.auth.jwt;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import lombok.RequiredArgsConstructor;
import org.example.carshering.auth.config.AuthProperties;
import org.example.carshering.common.security.UserPrincipal;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Component;

import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.UUID;

/**
 * Issues and validates JWT tokens signed with RSA-256 (RS256).
 *
 * Token types produced:
 *   • Access Token  — RFC 9068, typ=at+JWT, 15 min, used for every API call.
 *   • ID Token      — OIDC Core §2, typ=JWT,   1 h,  carries identity claims.
 *
 * Refresh tokens are opaque and managed by {@link org.example.carshering.auth.token.RefreshTokenService}.
 */
@Component
@RequiredArgsConstructor
public class JwtTokenProvider {

    private final RSAPrivateKey privateKey;
    private final RSAPublicKey  publicKey;
    private final AuthProperties authProperties;

    // ── Access Token ─────────────────────────────────────────────────────────
    // Standard claims (RFC 9068 / RFC 7519):
    //   sub  = login (resource-owner identifier for this server)
    //   iss  = token issuer URI
    //   iat  = issued-at
    //   exp  = expiration
    //   jti  = unique token ID (for future revocation / replay-detection)
    // Private claims:
    //   uid         = internal database ID
    //   email       = user e-mail
    //   authorities = list of Spring Security role strings
    //   token_use   = "access"  ← filter rejects any other value
    public String generateAccessToken(UserPrincipal principal) {
        Instant now = Instant.now();
        Instant exp = now.plus(authProperties.jwt().accessTokenTtlOrDefault());

        List<String> roles = principal.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .toList();

        return Jwts.builder()
                .header().add("typ", "at+JWT").and()
                .subject(principal.getUsername())
                .issuer(authProperties.jwt().issuerOrDefault())
                .issuedAt(Date.from(now))
                .expiration(Date.from(exp))
                .id(UUID.randomUUID().toString())
                .claim("uid", principal.getId())
                .claim("email", principal.getEmail())
                .claim("authorities", roles)
                .claim("banned", principal.isBanned())
                .claim("token_use", "access")
                .signWith(privateKey, Jwts.SIG.RS256)
                .compact();
    }

    // ── ID Token ──────────────────────────────────────────────────────────────
    // Standard OIDC claims (OIDC Core §2, §5):
    //   sub                = internal numeric user ID (opaque identifier per OIDC spec)
    //   iss                = issuer
    //   aud                = client / audience identifier
    //   iat / exp          = timing
    //   jti                = unique ID
    //   preferred_username = login
    //   email              = user e-mail
    //   email_verified     = boolean
    //   token_use          = "id"
    public String generateIdToken(UserPrincipal principal) {
        Instant now = Instant.now();
        Instant exp = now.plus(authProperties.jwt().idTokenTtlOrDefault());

        return Jwts.builder()
                .header().add("typ", "JWT").and()
                .subject(String.valueOf(principal.getId()))
                .issuer(authProperties.jwt().issuerOrDefault())
                .audience().add(authProperties.jwt().audienceOrDefault()).and()
                .issuedAt(Date.from(now))
                .expiration(Date.from(exp))
                .id(UUID.randomUUID().toString())
                .claim("preferred_username", principal.getUsername())
                .claim("email", principal.getEmail())
                .claim("email_verified", principal.isEmailVerified())
                .claim("token_use", "id")
                .signWith(privateKey, Jwts.SIG.RS256)
                .compact();
    }

    // ── Validation ────────────────────────────────────────────────────────────

    public Claims getClaims(String token) {
        return Jwts.parser()
                .verifyWith(publicKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public String getUsernameFromToken(String token) {
        return getClaims(token).getSubject();
    }

    public List<SimpleGrantedAuthority> getAuthoritiesFromToken(String token) {
        @SuppressWarnings("unchecked")
        List<String> roles = (List<String>) getClaims(token).get("authorities");
        return roles.stream().map(SimpleGrantedAuthority::new).toList();
    }

    public Long getIdFromToken(String token) {
        Object id = getClaims(token).get("uid");
        return id instanceof Integer i ? i.longValue() : (Long) id;
    }

    public RSAPublicKey getPublicKey() {
        return publicKey;
    }
}
