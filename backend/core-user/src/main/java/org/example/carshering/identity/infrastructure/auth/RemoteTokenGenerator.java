package org.example.carshering.identity.infrastructure.auth;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.carshering.common.domain.valueobject.ClientId;
import org.example.carshering.identity.api.dto.response.AuthResponse;
import org.example.carshering.identity.domain.model.Client;
import org.example.carshering.identity.domain.service.TokenGenerator;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Service
@Slf4j
@RequiredArgsConstructor
public class RemoteTokenGenerator implements TokenGenerator {

    private final RestClient authServiceClient;

    @Override
    public AuthResponse generateTokens(Client client) {
        TokensResponse resp = authServiceClient.post()
                .uri("/internal/tokens")
                .body(new TokensRequest(client.getClientId().value()))
                .retrieve()
                .body(TokensResponse.class);

        if (resp == null) {
            throw new IllegalStateException("auth-service returned empty token response");
        }
        return new AuthResponse("Bearer", resp.accessToken(), resp.refreshToken(), resp.idToken());
    }

    @Override
    public void invalidateRefreshToken(String token) {
        throw new UnsupportedOperationException("Call POST /api/logout on auth-service directly");
    }

    @Override
    public ClientId getClientIdFromRefreshToken(String refreshToken) {
        throw new UnsupportedOperationException("Call POST /api/refresh on auth-service directly");
    }

    private record TokensRequest(Long userId) {}

    private record TokensResponse(String accessToken, String refreshToken, String idToken) {}
}
