package org.example.carshering.identity.infrastructure.auth;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
public class AuthServiceClientConfig {

    @Value("${integration.auth-service.base-url:http://localhost:8082}")
    private String authServiceBaseUrl;

    @Bean
    public RestClient authServiceClient() {
        return RestClient.builder()
                .baseUrl(authServiceBaseUrl)
                .defaultHeader("Content-Type", "application/json")
                .build();
    }
}
