package org.example.carshering.rental.domain.repository.adapter;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.carshering.common.domain.valueobject.CarId;
import org.example.carshering.common.domain.valueobject.ClientId;
import org.example.carshering.rental.domain.model.Contract;
import org.example.carshering.rental.domain.repository.ContractDomainRepository;
import org.example.carshering.rental.domain.valueobject.ContractId;
import org.example.carshering.rental.domain.valueobject.RentalPeriod;
import org.example.carshering.rental.domain.valueobject.RentalStateType;
import org.example.carshering.rental.infrastructure.persistence.entity.ContractJpaEntity;
import org.example.carshering.rental.infrastructure.persistence.entity.ContractMapper;
import org.example.carshering.rental.infrastructure.persistence.repository.ContractRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
@Slf4j
@RequiredArgsConstructor
public class ContractRepositoryAdapter implements ContractDomainRepository {

    private final ContractMapper mapper;
    private final ContractRepository jpaRepository;

    @Override
    public Contract save(Contract contract) {
        ContractJpaEntity entity = mapper.toEntity(contract);
        log.info("Saving contract entity: {}", entity);
        ContractJpaEntity saved = jpaRepository.save(entity);
        log.info("Saved contract entity: {}", saved);
        return mapper.toDomain(saved);
    }

    @Override
    public Optional<Contract> findById(ContractId contractId) {
        return jpaRepository.findById(contractId.value()).map(mapper::toDomain);
    }

    @Override
    public Page<Contract> findByClientId(ClientId clientId, Pageable pageable) {
        return jpaRepository.findByClientId(clientId.value(), pageable).map(mapper::toDomain);
    }

    @Override
    public List<Contract> findOverlappingContracts(RentalPeriod rentalPeriod, CarId carId, ContractId excludeContractId) {
        return jpaRepository.findOverlappingContracts(
                rentalPeriod.getStartDate(),
                rentalPeriod.getEndDate(),
                carId.value(),
                excludeContractId != null ? excludeContractId.value() : null
        ).stream().map(mapper::toDomain).toList();
    }

    @Override
    public List<Contract> findActiveContractsForCarInPeriod(CarId carId, RentalPeriod period) {
        return jpaRepository.findByActiveContractsForCarInPeriod(
                period.getStartDate(),
                period.getEndDate(),
                carId.value()
        ).stream().map(mapper::toDomain).toList();
    }

    @Override
    public Optional<Contract> getContractByIdAndClientId(ContractId contractId, ClientId clientId) {
        return jpaRepository.findByIdAndUserId(contractId.value(), clientId.value())
                .map(mapper::toDomain);
    }

    @Override
    public boolean isCarAvailable(CarId carId, RentalPeriod period) {
        return jpaRepository.findByActiveContractsForCarInPeriod(
                period.getStartDate(),
                period.getEndDate(),
                carId.value()
        ).isEmpty();
    }

    @Override
    public List<Contract> findOverlappingContracts(CarId carId, RentalPeriod period) {
        return jpaRepository.findByActiveContractsForCarInPeriod(
                period.getStartDate(),
                period.getEndDate(),
                carId.value()
        ).stream().map(mapper::toDomain).toList();
    }

    @Override
    public List<Contract> findConfirmedContractsWithStartDateBefore(LocalDateTime now) {
        return jpaRepository.findContractJpaEntitiesByState_ConfirmedAndPeriod_StartDateBefore(now)
                .stream().map(mapper::toDomain).toList();
    }

    @Override
    public List<Contract> saveAll(List<Contract> contractsToActivate) {
        List<ContractJpaEntity> saved = jpaRepository.saveAll(
                contractsToActivate.stream().map(mapper::toEntity).toList()
        );
        return saved.stream().map(mapper::toDomain).toList();
    }

    @Override
    public List<Contract> findActiveContractsWithEndDateBefore(LocalDateTime now) {
        return jpaRepository.findContractJpaEntitiesByState_ActiveAndPeriod_EndDateBefore(
                RentalStateType.ACTIVE.name(), now
        ).stream().map(mapper::toDomain).toList();
    }

    @Override
    public Page<Contract> findAllByFilter(RentalStateType status, ClientId clientId, CarId carId, Pageable pageable) {
        return jpaRepository.findAllByFilter(
                status != null ? status.name() : null,
                clientId != null ? clientId.value() : null,
                carId != null ? carId.value() : null,
                pageable
        ).map(mapper::toDomain);
    }
}
