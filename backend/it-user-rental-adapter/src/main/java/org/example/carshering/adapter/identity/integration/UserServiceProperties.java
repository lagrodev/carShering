package org.example.carshering.adapter.identity.integration;

import jakarta.validation.constraints.NotBlank;
import org.hibernate.validator.constraints.URL;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("integration.user-service")
public record UserServiceProperties(
        @URL @NotBlank String baseUrl
) {
}
