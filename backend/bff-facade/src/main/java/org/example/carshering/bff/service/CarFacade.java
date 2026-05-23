package org.example.carshering.bff.service;

import lombok.RequiredArgsConstructor;
import org.example.carshering.common.domain.valueobject.CarId;
import org.example.carshering.common.domain.valueobject.ClientId;
import org.example.carshering.fleet.api.dto.responce.CarDetailResponse;
import org.example.carshering.fleet.api.dto.responce.CarListItemResponse;
import org.example.carshering.fleet.api.mapper.CarApiMapper;
import org.example.carshering.fleet.application.dto.response.CarDto;
import org.example.carshering.fleet.application.port.FavoriteCheckPort;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
@RequiredArgsConstructor
public class CarFacade {

    private final FavoriteCheckPort favoriteCheckPort;
    private final CarApiMapper carApiMapper;

    public CarDetailResponse toDetailResponse(CarDto carDto, Long userId) {
        boolean isFavorite = favoriteCheckPort.isFavorite(new ClientId(userId), new CarId(carDto.id()));
        return carApiMapper.toDetailResponse(carDto, isFavorite);
    }

    public CarDetailResponse toDetailResponse(CarDto carDto) {
        return carApiMapper.toDetailResponse(carDto, false);
    }

    public CarListItemResponse toListItemResponse(CarDto carDto, Long userId) {
        boolean isFavorite = favoriteCheckPort.isFavorite(new ClientId(userId), new CarId(carDto.id()));
        return carApiMapper.toListItemResponse(carDto, isFavorite);
    }

    public Page<CarListItemResponse> toListItemResponsePage(Page<CarDto> carDtos, Long userId) {
        if (userId == null) {
            return carDtos.map(carDto -> carApiMapper.toListItemResponse(carDto, false));
        }
        Set<Long> favoriteCarIds = favoriteCheckPort.getFavoriteCarIds(new ClientId(userId));
        return carDtos.map(carDto -> {
            boolean isFavorite = favoriteCarIds.contains(carDto.id());
            return carApiMapper.toListItemResponse(carDto, isFavorite);
        });
    }

    public Page<CarListItemResponse> toListItemResponsePage(Page<CarDto> carDtos) {
        return carDtos.map(carDto -> carApiMapper.toListItemResponse(carDto, false));
    }
}
