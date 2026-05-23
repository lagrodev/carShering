package org.example.carshering.bff.service;

import lombok.RequiredArgsConstructor;
import org.example.carshering.bff.mapper.ContractResponseMapper;
import org.example.carshering.common.domain.valueobject.CarId;
import org.example.carshering.fleet.application.service.CarApplicationService;
import org.example.carshering.identity.application.dto.response.ClientDto;
import org.example.carshering.identity.application.service.ClientApplicationService;
import org.example.carshering.rental.api.dto.response.ContractResponse;
import org.example.carshering.rental.application.dto.response.ContractDto;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
@RequiredArgsConstructor
public class ContractResponseFacade {

    private final CarApplicationService carService;
    private final CarFacade carFacade;
    private final ClientApplicationService clientService;
    private final ContractResponseMapper responseMapper;

    public ContractResponse getContractResponse(ContractDto contract) {
        var car = carFacade.toDetailResponse(carService.getCarById(new CarId(contract.carId())));
        ClientDto client = clientService.findUser(contract.clientId());
        return responseMapper.toResponse(contract, car, client);
    }

    public BigDecimal getCarPricePerHour(Long carId) {
        return carService.getCarById(new CarId(carId)).dailyRate();
    }

    public Page<ContractResponse> getContractsResponses(Page<ContractDto> contracts) {
        return contracts.map(this::getContractResponse);
    }
}
