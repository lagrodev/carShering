package org.example.carshering.rental.domain.service;

import org.example.carshering.common.domain.valueobject.CarId;
import org.example.carshering.common.domain.valueobject.Money;
import org.example.carshering.rental.domain.model.Contract;
import org.example.carshering.rental.domain.valueobject.ContractId;
import org.example.carshering.rental.domain.valueobject.RentalPeriod;

public interface RentalDomainService {

    Money calculateCancellationFee(Contract contract);

    boolean canCanceledWithoutFee(Contract contract);

    boolean isCarAvailableForRental(CarId carId, RentalPeriod rentalPeriod, ContractId contractId);
}
