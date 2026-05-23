package org.example.carshering.auth.controller;

import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.carshering.auth.controller.dto.LoginRequest;
import org.example.carshering.auth.service.AuthService;
import org.example.carshering.auth.service.AuthTokens;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController("jwtAuthController")
@RequestMapping("/api")
@RequiredArgsConstructor
public class AuthController {

    private static final int ACCESS_TOKEN_MAX_AGE  = 15 * 60;
    private static final int REFRESH_TOKEN_MAX_AGE = 30 * 24 * 60 * 60;
    private static final int ID_TOKEN_MAX_AGE       = 60 * 60;

    private final AuthService authService;

    @PostMapping("/auth")
    public ResponseEntity<?> login(@RequestBody @Valid LoginRequest request) {
        AuthTokens tokens = authService.login(request.username(), request.password());
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, accessCookie(tokens.accessToken()).toString())
                .header(HttpHeaders.SET_COOKIE, refreshCookie(tokens.refreshToken()).toString())
                .header(HttpHeaders.SET_COOKIE, idCookie(tokens.idToken()).toString())
                .body(Map.of("message", "Login successful"));
    }

    @PostMapping("/refresh")
    public ResponseEntity<?> refresh(
            @CookieValue(value = "refresh_token", required = false) String refreshToken
    ) {
        if (refreshToken == null || refreshToken.isBlank()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .header(HttpHeaders.SET_COOKIE, clearCookie("access_token").toString())
                    .header(HttpHeaders.SET_COOKIE, clearCookie("refresh_token").toString())
                    .header(HttpHeaders.SET_COOKIE, clearCookie("id_token").toString())
                    .body(Map.of("error", "Missing refresh token"));
        }
        AuthTokens tokens = authService.refresh(refreshToken);
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, accessCookie(tokens.accessToken()).toString())
                .header(HttpHeaders.SET_COOKIE, refreshCookie(tokens.refreshToken()).toString())
                .header(HttpHeaders.SET_COOKIE, idCookie(tokens.idToken()).toString())
                .body(Map.of("message", "Tokens refreshed"));
    }

    @PostMapping("/logout")
    public ResponseEntity<?> logout(
            @CookieValue(value = "refresh_token", required = false) String refreshToken,
            HttpServletResponse response
    ) {
        if (refreshToken != null && !refreshToken.isBlank()) {
            authService.logout(refreshToken);
        }
        response.addHeader(HttpHeaders.SET_COOKIE, clearCookie("access_token").toString());
        response.addHeader(HttpHeaders.SET_COOKIE, clearCookie("refresh_token").toString());
        response.addHeader(HttpHeaders.SET_COOKIE, clearCookie("id_token").toString());
        return ResponseEntity.ok(Map.of("message", "Logged out"));
    }

    private ResponseCookie accessCookie(String value) {
        return buildCookie("access_token", value, ACCESS_TOKEN_MAX_AGE);
    }

    private ResponseCookie refreshCookie(String value) {
        return ResponseCookie.from("refresh_token", value)
                .httpOnly(true).secure(false).path("/api/refresh")
                .maxAge(REFRESH_TOKEN_MAX_AGE).sameSite("Strict").build();
    }

    private ResponseCookie idCookie(String value) {
        return buildCookie("id_token", value, ID_TOKEN_MAX_AGE);
    }

    private ResponseCookie buildCookie(String name, String value, int maxAgeSeconds) {
        return ResponseCookie.from(name, value)
                .httpOnly(true).secure(false).path("/api")
                .maxAge(maxAgeSeconds).sameSite("Lax").build();
    }

    private ResponseCookie clearCookie(String name) {
        String path = "refresh_token".equals(name) ? "/api/refresh" : "/api";
        return ResponseCookie.from(name, "")
                .httpOnly(true).secure(false).path(path)
                .maxAge(0).sameSite("Strict").build();
    }
}
