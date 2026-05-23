package org.example.carshering.rental.domain.service.impl;

import lombok.RequiredArgsConstructor;
import org.example.carshering.common.domain.valueobject.CarId;
import org.example.carshering.common.domain.valueobject.Money;
import org.example.carshering.rental.domain.model.Contract;
import org.example.carshering.rental.domain.repository.ContractDomainRepository;
import org.example.carshering.rental.domain.service.RentalDomainService;
import org.example.carshering.rental.domain.valueobject.ContractId;
import org.example.carshering.rental.domain.valueobject.RentalPeriod;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

@Service
@RequiredArgsConstructor
public class RentalDomainServiceImpl implements RentalDomainService {

    private final ContractDomainRepository contractRepository;

    @Override
    public Money calculateCancellationFee(Contract contract) {
        if (canCanceledWithoutFee(contract)) {
            return Money.zero("rub");
        }
        return contract.getTotalCost().multiply(BigDecimal.valueOf(0.3));
    }

    @Override
    public boolean canCanceledWithoutFee(Contract contract) {
        long daysUntilStart = ChronoUnit.DAYS.between(
                LocalDateTime.now(),
                contract.getRentalPeriod().getStartDate()
        );
        return daysUntilStart > 5;
    }

    @Override
    public boolean isCarAvailableForRental(CarId carId, RentalPeriod rentalPeriod, ContractId contractId) {
        return contractRepository.findOverlappingContracts(rentalPeriod, carId, contractId).isEmpty();
    }
}
