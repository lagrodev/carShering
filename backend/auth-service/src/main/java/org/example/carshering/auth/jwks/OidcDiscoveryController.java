package org.example.carshering.auth.jwks;

import lombok.RequiredArgsConstructor;
import org.example.carshering.auth.config.AuthProperties;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * OpenID Connect Discovery endpoint (OIDC Core §4 / RFC 8414).
 *
 * Endpoint: GET /.well-known/openid-configuration
 *
 * Allows any OIDC-aware client or tool (Postman, Keycloak, API gateways)
 * to auto-discover all auth endpoints and supported capabilities.
 */
@RestController
@RequiredArgsConstructor
public class OidcDiscoveryController {

    private final AuthProperties authProperties;

    @GetMapping("/.well-known/openid-configuration")
    public Map<String, Object> discovery() {
        String issuer = authProperties.jwt().issuerOrDefault();

        Map<String, Object> metadata = new LinkedHashMap<>();
        // Required fields (OIDC Discovery §3)
        metadata.put("issuer",                                issuer);
        metadata.put("authorization_endpoint",                issuer + "/oauth2/authorize");
        metadata.put("token_endpoint",                        issuer + "/api/auth");
        metadata.put("userinfo_endpoint",                     issuer + "/api/profile/me");
        metadata.put("jwks_uri",                              issuer + "/.well-known/jwks.json");
        metadata.put("end_session_endpoint",                  issuer + "/api/logout");

        // Token refresh
        metadata.put("token_endpoint_auth_methods_supported",
                List.of("client_secret_post", "client_secret_basic"));

        // Supported grant types
        metadata.put("grant_types_supported",
                List.of("authorization_code", "refresh_token"));

        // Response types
        metadata.put("response_types_supported",
                List.of("code"));

        // PKCE support (RFC 7636)
        metadata.put("code_challenge_methods_supported",
                List.of("S256"));

        // Scopes
        metadata.put("scopes_supported",
                List.of("openid", "profile", "email"));

        // Subject types
        metadata.put("subject_types_supported",
                List.of("public"));

        // Signing algorithms
        metadata.put("id_token_signing_alg_values_supported",
                List.of("RS256"));
        metadata.put("token_endpoint_auth_signing_alg_values_supported",
                List.of("RS256"));

        // Claims
        metadata.put("claims_supported",
                List.of("sub", "iss", "aud", "exp", "iat", "jti",
                        "email", "email_verified",
                        "preferred_username", "token_use"));

        return metadata;
    }
}
