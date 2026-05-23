package org.example.carshering.auth.service;

import lombok.RequiredArgsConstructor;
import org.example.carshering.auth.jwt.JwtTokenProvider;
import org.example.carshering.auth.token.RefreshTokenService;
import org.example.carshering.auth.user.service.AuthUserDetailsService;
import org.example.carshering.common.security.UserPrincipal;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final AuthUserDetailsService userDetailsService;
    private final JwtTokenProvider jwtTokenProvider;
    private final RefreshTokenService refreshTokenService;
    private final PasswordEncoder passwordEncoder;

    public AuthTokens login(String username, String rawPassword) {
        UserPrincipal principal = userDetailsService.loadUserByUsername(username);

        if (!passwordEncoder.matches(rawPassword, principal.getPassword())) {
            throw new BadCredentialsException("Invalid credentials");
        }
        if (principal.isBanned()) {
            throw new LockedException("Account has been blocked");
        }
        if (principal.isDeleted()) {
            throw new BadCredentialsException("Account not found");
        }

        return buildTokens(principal);
    }

    public AuthTokens refresh(String rawRefreshToken) {
        Long userId = refreshTokenService.rotate(rawRefreshToken);
        UserPrincipal principal = userDetailsService.loadUserById(userId);

        if (principal.isBanned()) {
            throw new LockedException("Account has been blocked");
        }

        return buildTokens(principal);
    }

    public void logout(String rawRefreshToken) {
        refreshTokenService.invalidateToken(rawRefreshToken);
    }

    public AuthTokens generateForUser(Long userId) {
        UserPrincipal principal = userDetailsService.loadUserById(userId);
        return buildTokens(principal);
    }

    private AuthTokens buildTokens(UserPrincipal principal) {
        String accessToken  = jwtTokenProvider.generateAccessToken(principal);
        String idToken      = jwtTokenProvider.generateIdToken(principal);
        String refreshToken = refreshTokenService.create(principal.getId());
        return new AuthTokens(accessToken, refreshToken, idToken);
    }
}
