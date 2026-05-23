package org.example.carshering.identity.api.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;

/**
 * Authentication response returned on login / refresh / OAuth2 callback.
 *
 * Token types:
 *   accessToken  — JWT RS256 (RFC 9068), 15 min, send as Bearer header or access_token cookie.
 *   refreshToken — opaque, 30 days, stored HttpOnly in refresh_token cookie.
 *   idToken      — JWT RS256 (OIDC), 1 h, identity claims, stored HttpOnly in id_token cookie.
 */
@Schema(description = "Authentication response with all token types")
@Builder
public record AuthResponse(
        @Schema(description = "Token type", example = "Bearer")
        String type,

        @Schema(description = "Access token — RS256 JWT, 15 min. " +
                              "Send as 'Authorization: Bearer <token>' or via access_token cookie.")
        String accessToken,

        @Schema(description = "Refresh token — opaque, 30 days. " +
                              "Stored HttpOnly; used exclusively at POST /api/refresh.")
        String refreshToken,

        @Schema(description = "ID token — RS256 JWT (OIDC), 1 h. " +
                              "Contains identity claims: sub, email, preferred_username, email_verified.")
        String idToken
) {
}
