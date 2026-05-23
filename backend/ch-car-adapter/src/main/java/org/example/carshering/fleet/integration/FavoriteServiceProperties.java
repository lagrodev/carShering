package org.example.carshering.fleet.integration;

import jakarta.validation.constraints.NotBlank;
import org.hibernate.validator.constraints.URL;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("integration.favorite-service")
public record FavoriteServiceProperties(
        @URL @NotBlank String baseUrl
) {
}
