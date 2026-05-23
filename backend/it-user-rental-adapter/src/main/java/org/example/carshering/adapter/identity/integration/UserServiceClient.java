package org.example.carshering.adapter.identity.integration;

import org.example.carshering.adapter.identity.domain.dto.response.ClientStatusResponse;
import org.example.carshering.common.http.annotation.DeclarativeHttpClient;
import org.example.carshering.common.http.annotation.HttpClient;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.service.annotation.GetExchange;
import org.springframework.web.service.annotation.HttpExchange;

@DeclarativeHttpClient(
        httpClient = @HttpClient(name = "user-service"),
        properties = UserServiceProperties.class)
@HttpExchange
public interface UserServiceClient {

    @GetExchange("/{id}/status")
    ClientStatusResponse getClientStatus(@PathVariable Long id);
}
