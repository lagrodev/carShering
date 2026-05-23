package org.example.carshering.fleet.application.port;

import org.example.carshering.common.domain.valueobject.CarId;
import org.example.carshering.common.domain.valueobject.ClientId;

import java.util.Set;

public interface FavoriteCheckPort {
    boolean isFavorite(ClientId clientId, CarId carId);
    Set<Long> getFavoriteCarIds(ClientId clientId);
}
