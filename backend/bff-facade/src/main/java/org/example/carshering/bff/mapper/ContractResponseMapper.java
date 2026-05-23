package org.example.carshering.bff.mapper;

import org.example.carshering.fleet.api.dto.responce.CarDetailResponse;
import org.example.carshering.identity.application.dto.response.ClientDto;
import org.example.carshering.rental.api.dto.response.ContractResponse;
import org.example.carshering.rental.application.dto.response.ContractDto;
import org.springframework.stereotype.Component;

@Component
public class ContractResponseMapper {

    public ContractResponse toResponse(ContractDto contract, CarDetailResponse car, ClientDto client) {
        return new ContractResponse(
                contract.id(),
                contract.totalCost(),
                car.brand(),
                car.model(),
                car.bodyType(),
                car.carClass(),
                car.yearOfIssue(),
                client.lastName(),
                contract.startDate(),
                contract.endDate(),
                car.vin(),
                car.gosNumber(),
                contract.state()
        );
    }
}
