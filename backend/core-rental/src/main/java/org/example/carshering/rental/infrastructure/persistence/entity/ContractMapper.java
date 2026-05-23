package org.example.carshering.rental.infrastructure.persistence.entity;

import org.example.carshering.common.domain.valueobject.CarId;
import org.example.carshering.common.domain.valueobject.ClientId;
import org.example.carshering.rental.domain.model.Contract;
import org.example.carshering.rental.domain.valueobject.ContractId;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public abstract class ContractMapper {

    @Mapping(source = "id.value", target = "id")
    @Mapping(source = "clientId.value", target = "clientId")
    @Mapping(source = "carId.value", target = "carId")
    @Mapping(source = "rentalPeriod", target = "period")
    @Mapping(source = "totalCost", target = "totalCost")
    @Mapping(source = "state", target = "state")
    @Mapping(source = "comment", target = "comment")
    public abstract ContractJpaEntity toEntity(Contract contract);

    public Contract toDomain(ContractJpaEntity entity) {
        if (entity == null) {
            return null;
        }
        return Contract.restore(
                entity.getId() != null ? new ContractId(entity.getId()) : null,
                new ClientId(entity.getClientId()),
                new CarId(entity.getCarId()),
                entity.getPeriod(),
                entity.getTotalCost(),
                entity.getState(),
                entity.getComment()
        );
    }
}
