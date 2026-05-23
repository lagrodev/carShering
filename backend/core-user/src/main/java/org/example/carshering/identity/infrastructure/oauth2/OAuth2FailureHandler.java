package org.example.carshering.identity.infrastructure.oauth2;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * Redirects to the frontend error page when GitHub OAuth2 authorization fails.
 *
 * The frontend reads the `error` query parameter to display a human-readable message.
 * Example redirect: http://localhost:5176/oauth2/error?message=access_denied
 */
@Slf4j
@Component
public class OAuth2FailureHandler implements AuthenticationFailureHandler {

    @Value("${frontend.address}")
    private String frontendAddress;

    @Value("${frontend.port}")
    private int frontendPort;

    @Override
    public void onAuthenticationFailure(HttpServletRequest request,
                                        HttpServletResponse response,
                                        AuthenticationException exception) throws IOException {
        log.warn("OAuth2 authentication failed: {}", exception.getMessage());

        String message = URLEncoder.encode(exception.getMessage(), StandardCharsets.UTF_8);
        String redirectUrl = "http://" + frontendAddress + ":" + frontendPort
                + "/oauth2/error?message=" + message;

        response.sendRedirect(redirectUrl);
    }
}
