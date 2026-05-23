package org.example.carshering.fleet.service;

import lombok.RequiredArgsConstructor;
import org.example.carshering.common.domain.valueobject.CarId;
import org.example.carshering.common.domain.valueobject.ClientId;
import org.example.carshering.fleet.application.port.FavoriteCheckPort;
import org.example.carshering.fleet.integration.FavoriteServiceClient;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
@RequiredArgsConstructor
public class FavoriteCheckAdapter implements FavoriteCheckPort {

    private final FavoriteServiceClient favoriteServiceClient;

    @Override
    public boolean isFavorite(ClientId clientId, CarId carId) {
        return favoriteServiceClient.isFavorite(clientId.value(), carId.value());
    }

    @Override
    public Set<Long> getFavoriteCarIds(ClientId clientId) {
        return favoriteServiceClient.getFavoriteCarIds(clientId.value());
    }
}
