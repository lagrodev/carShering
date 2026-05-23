package org.example.carshering.fleet.integration;

import org.example.carshering.common.http.annotation.DeclarativeHttpClient;
import org.example.carshering.common.http.annotation.HttpClient;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.service.annotation.GetExchange;
import org.springframework.web.service.annotation.HttpExchange;

import java.util.Set;

@DeclarativeHttpClient(
        httpClient = @HttpClient(name = "favorite-service"),
        properties = FavoriteServiceProperties.class)
@HttpExchange
public interface FavoriteServiceClient {

    @GetExchange("/{clientId}/cars/{carId}")
    boolean isFavorite(@PathVariable Long clientId, @PathVariable Long carId);

    @GetExchange("/{clientId}/car-ids")
    Set<Long> getFavoriteCarIds(@PathVariable Long clientId);
}
