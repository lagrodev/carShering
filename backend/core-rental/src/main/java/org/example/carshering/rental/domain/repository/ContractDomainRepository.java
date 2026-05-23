package org.example.carshering.rental.domain.repository;

import org.example.carshering.common.domain.valueobject.CarId;
import org.example.carshering.common.domain.valueobject.ClientId;
import org.example.carshering.rental.domain.model.Contract;
import org.example.carshering.rental.domain.valueobject.ContractId;
import org.example.carshering.rental.domain.valueobject.RentalPeriod;
import org.example.carshering.rental.domain.valueobject.RentalStateType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface ContractDomainRepository {

    Contract save(Contract contract);

    Optional<Contract> findById(ContractId contractId);

    Page<Contract> findByClientId(ClientId clientId, Pageable pageable);

    List<Contract> findOverlappingContracts(RentalPeriod rentalPeriod, CarId carId, ContractId excludeContractId);

    List<Contract> findActiveContractsForCarInPeriod(CarId carId, RentalPeriod period);

    Optional<Contract> getContractByIdAndClientId(ContractId contractId, ClientId clientId);

    boolean isCarAvailable(CarId carId, RentalPeriod period);

    List<Contract> findOverlappingContracts(CarId carId, RentalPeriod period);

    List<Contract> findConfirmedContractsWithStartDateBefore(LocalDateTime now);

    List<Contract> saveAll(List<Contract> contractsToActivate);

    List<Contract> findActiveContractsWithEndDateBefore(LocalDateTime now);

    // brand/bodyType/carClass filters removed: cross-context join → to be re-added via BFF/it-adapter (E11, E12)
    Page<Contract> findAllByFilter(RentalStateType status, ClientId clientId, CarId carId, Pageable pageable);
}
