package org.example.carshering.identity.infrastructure.oauth2;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.carshering.identity.api.dto.response.AuthResponse;
import org.example.carshering.identity.domain.model.Client;
import org.example.carshering.identity.domain.repository.ClientDomainRepository;
import org.example.carshering.identity.domain.service.TokenGenerator;
import org.example.carshering.identity.domain.valueobject.role.RoleId;
import org.example.carshering.identity.domain.valueobject.user.Email;
import org.example.carshering.identity.domain.valueobject.user.Login;
import org.example.carshering.identity.domain.valueobject.user.Password;
import org.example.carshering.identity.domain.valueobject.user.Phone;
import org.example.carshering.identity.infrastructure.persistence.entity.Oauth2LinkedAccountJpaEntity;
import org.example.carshering.identity.infrastructure.persistence.repository.Oauth2LinkedAccountRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.util.Optional;
import java.util.UUID;

/**
 * Handles successful GitHub OAuth2 authorization.
 *
 * Flow:
 *   1. Extract GitHub user attributes (id, login, email, name).
 *   2. Lookup existing linked account by (provider=github, provider_id).
 *   3. If not found — find client by email or create a new one.
 *   4. Link the OAuth2 account (idempotent).
 *   5. Generate Access + Refresh + ID tokens.
 *   6. Set HttpOnly cookies and redirect to the frontend callback URL.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OAuth2SuccessHandler implements AuthenticationSuccessHandler {

    private static final String PROVIDER      = "github";
    private static final long   DEFAULT_ROLE  = 2L;   // USER
    private static final String PLACEHOLDER_PHONE = "+70000000000";

    private final ClientDomainRepository            clientRepository;
    private final Oauth2LinkedAccountRepository     linkedAccountRepository;
    private final TokenGenerator                    tokenGenerator;

    @Value("${frontend.address}")
    private String frontendAddress;

    @Value("${frontend.port}")
    private int frontendPort;

    @Override
    @Transactional
    public void onAuthenticationSuccess(HttpServletRequest request,
                                        HttpServletResponse response,
                                        Authentication authentication) throws IOException {
        OAuth2User oauth2User = (OAuth2User) authentication.getPrincipal();

        // GitHub sends `id` as Integer
        String providerId       = String.valueOf(oauth2User.getAttribute("id"));
        String githubLogin      = oauth2User.getAttribute("login");
        String githubEmail      = oauth2User.getAttribute("email");
        String githubName       = oauth2User.getAttribute("name");

        log.info("OAuth2 login: provider={} providerId={} login={}", PROVIDER, providerId, githubLogin);

        Client client = resolveClient(providerId, githubLogin, githubEmail, githubName);
        AuthResponse tokens = tokenGenerator.generateTokens(client);

        setTokenCookies(response, tokens);

        String redirectUrl = "http://" + frontendAddress + ":" + frontendPort + "/oauth2/callback";
        response.sendRedirect(redirectUrl);
    }

    // ── Client resolution ─────────────────────────────────────────────────────

    private Client resolveClient(String providerId, String githubLogin,
                                 String githubEmail, String githubName) {

        // 1. Already linked to this provider — just load the existing client
        Optional<Oauth2LinkedAccountJpaEntity> existingLink =
                linkedAccountRepository.findByProviderAndProviderId(PROVIDER, providerId);

        if (existingLink.isPresent()) {
            return clientRepository.findById(
                    new org.example.carshering.common.domain.valueobject.ClientId(existingLink.get().getClientId()))
                    .orElseThrow(() -> new IllegalStateException(
                            "Linked client " + existingLink.get().getClientId() + " not found"));
        }

        // 2. First login via this provider — find by email or create
        String safeEmail = resolveEmail(githubLogin, githubEmail);
        Client client = clientRepository.findByEmail(Email.of(safeEmail))
                .orElseGet(() -> createClientFromGitHub(githubLogin, safeEmail, githubName));

        // 3. Persist the link so next login is fast (step 1)
        Oauth2LinkedAccountJpaEntity link = Oauth2LinkedAccountJpaEntity.builder()
                .clientId(client.getClientId().value())
                .provider(PROVIDER)
                .providerId(providerId)
                .providerEmail(githubEmail)
                .providerUsername(githubLogin)
                .build();
        linkedAccountRepository.save(link);

        return client;
    }

    private Client createClientFromGitHub(String githubLogin, String email, String githubName) {
        String firstName = parseFirstName(githubLogin, githubName);
        String lastName  = parseLastName(githubName);
        String login     = uniqueLogin(githubLogin);

        // Password.ofEncoded() BCrypt-encodes internally — OAuth2 account cannot log in via password
        Client client = Client.create(
                firstName,
                lastName,
                Login.of(login),
                Email.of(email),
                Password.ofEncoded(UUID.randomUUID().toString()),
                Phone.of(PLACEHOLDER_PHONE)
        );
        client.changeRole(new RoleId(DEFAULT_ROLE));
        client.verifyEmail();   // Provider already verified the email

        return clientRepository.save(client);
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    /** GitHub may omit email for private accounts — fall back to GitHub's noreply address. */
    private String resolveEmail(String githubLogin, String githubEmail) {
        if (githubEmail != null && !githubEmail.isBlank()) return githubEmail;
        return githubLogin + "@users.noreply.github.com";
    }

    /** If the GitHub login is taken, append a suffix to make it unique. */
    private String uniqueLogin(String githubLogin) {
        if (clientRepository.findByLogin(Login.of(githubLogin)).isEmpty()) {
            return githubLogin;
        }
        return githubLogin + "_gh" + UUID.randomUUID().toString().substring(0, 4);
    }

    private String parseFirstName(String fallback, String fullName) {
        if (fullName != null && !fullName.isBlank()) return fullName.split(" ")[0];
        return fallback;
    }

    private String parseLastName(String fullName) {
        if (fullName != null && fullName.contains(" ")) return fullName.split(" ", 2)[1];
        return "";
    }

    // ── Cookie setup ──────────────────────────────────────────────────────────

    private void setTokenCookies(HttpServletResponse response, AuthResponse tokens) {
        response.addHeader(HttpHeaders.SET_COOKIE,
                buildCookie("access_token",  tokens.accessToken(),  15 * 60).toString());
        response.addHeader(HttpHeaders.SET_COOKIE,
                buildCookie("refresh_token", tokens.refreshToken(), 30 * 24 * 60 * 60, "/api/refresh", "Strict").toString());
        response.addHeader(HttpHeaders.SET_COOKIE,
                buildCookie("id_token",      tokens.idToken(),      60 * 60).toString());
    }

    private ResponseCookie buildCookie(String name, String value, int maxAge) {
        return buildCookie(name, value, maxAge, "/api", "Lax");
    }

    private ResponseCookie buildCookie(String name, String value, int maxAge,
                                       String path, String sameSite) {
        return ResponseCookie.from(name, value)
                .httpOnly(true)
                .secure(false)      // true in production (HTTPS)
                .path(path)
                .maxAge(maxAge)
                .sameSite(sameSite)
                .build();
    }
}
