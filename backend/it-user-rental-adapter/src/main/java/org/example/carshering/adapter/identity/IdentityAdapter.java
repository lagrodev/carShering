package org.example.carshering.adapter.identity;

import lombok.RequiredArgsConstructor;
import org.example.carshering.adapter.identity.integration.UserServiceClient;
import org.example.carshering.common.domain.valueobject.ClientId;
import org.example.carshering.rental.application.port.IdentityPort;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class IdentityAdapter implements IdentityPort {

    private final UserServiceClient userServiceClient;

    @Override
    public boolean isClientVerified(ClientId clientId) {
        return userServiceClient.getClientStatus(clientId.value()).verified();
    }

    @Override
    public boolean isClientActive(ClientId clientId) {
        return userServiceClient.getClientStatus(clientId.value()).active();
    }

    @Override
    public String getClientEmail(ClientId clientId) {
        return userServiceClient.getClientStatus(clientId.value()).email();
    }
}
