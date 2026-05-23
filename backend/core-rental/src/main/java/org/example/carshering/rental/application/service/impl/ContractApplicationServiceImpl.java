package org.example.carshering.rental.application.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.carshering.common.domain.valueobject.CarId;
import org.example.carshering.common.domain.valueobject.ClientId;
import org.example.carshering.common.domain.valueobject.Money;
import org.example.carshering.common.exceptions.custom.BannedClientAccessException;
import org.example.carshering.common.exceptions.custom.CarUnavailableOnDatesException;
import org.example.carshering.common.exceptions.custom.EmailNotVerifiedException;
import org.example.carshering.common.exceptions.custom.NotFoundException;
import org.example.carshering.common.exceptions.custom.UnauthorizedContractAccessException;
import org.example.carshering.rental.api.dto.request.CreateContractRequest;
import org.example.carshering.rental.api.dto.request.FilterContractRequest;
import org.example.carshering.rental.api.dto.request.UpdateContractRequest;
import org.example.carshering.rental.application.dto.response.ContractDto;
import org.example.carshering.rental.application.mapper.ContractMapperForApplication;
import org.example.carshering.rental.application.port.IdentityPort;
import org.example.carshering.rental.application.port.PaymentPort;
import org.example.carshering.rental.application.service.ContractApplicationService;
import org.example.carshering.rental.domain.model.Contract;
import org.example.carshering.rental.domain.repository.ContractDomainRepository;
import org.example.carshering.rental.domain.service.RentalDomainService;
import org.example.carshering.rental.domain.valueobject.ContractId;
import org.example.carshering.rental.domain.valueobject.RentalPeriod;
import org.example.carshering.rental.domain.valueobject.RentalStateType;
import org.example.carshering.rental.infrastructure.kafka.ContractKafkaProducer;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
@Slf4j
@RequiredArgsConstructor
public class ContractApplicationServiceImpl implements ContractApplicationService {

    private final ContractDomainRepository contractRepository;
    private final RentalDomainService rentalDomainService;
    private final ContractMapperForApplication contractMapper;
    private final IdentityPort identityPort;
    private final PaymentPort paymentPort;
    private final ContractKafkaProducer kafkaProducer;

    @Transactional
    @Override
    public void cancelContractByUser(ClientId clientId, ContractId contractId) {
        Contract contract = contractRepository.getContractByIdAndClientId(contractId, clientId)
                .orElseThrow(() -> new NotFoundException("Contract not found"));

        if (!contract.getClientId().equals(clientId)) {
            throw new UnauthorizedContractAccessException("Contract not found for this client");
        }

        boolean withoutFee = rentalDomainService.canCanceledWithoutFee(contract);

        if (withoutFee) {
            contract.cancel();
            contractRepository.save(contract);
            kafkaProducer.publishContractCancelled(contract, "CLIENT");
        } else {
            contract.requestCancellation();
            contractRepository.save(contract);
        }
    }

    @Transactional
    @Override
    public void cancelContractByAdmin(ContractId contractId) {
        Contract contract = contractRepository.findById(contractId)
                .orElseThrow(() -> new NotFoundException("Contract not found"));
        contract.cancel();
        contractRepository.save(contract);
        kafkaProducer.publishContractCancelled(contract, "ADMIN");
    }

    @Transactional
    @Override
    public void confirmContract(ContractId contractId) {
        Contract contract = contractRepository.findById(contractId)
                .orElseThrow(() -> new NotFoundException("Contract not found"));
        contract.confirm();
        contractRepository.save(contract);
        paymentPort.requestPayment(contractId.value(), contract.getTotalCost());
        kafkaProducer.publishContractConfirmed(contract);
    }

    @Override
    @Transactional
    public void activateConfirmedContracts() {
        LocalDateTime now = LocalDateTime.now();
        List<Contract> contractsToActivate = contractRepository.findConfirmedContractsWithStartDateBefore(now);

        if (contractsToActivate.isEmpty()) {
            return;
        }

        for (Contract contract : contractsToActivate) {
            contract.activate();
        }
        contractRepository.saveAll(contractsToActivate);
        // No separate ContractActivatedEvent in catalog — car state moves to ACTIVE when confirmed
    }

    @Transactional
    @Override
    public void completeActiveContracts() {
        LocalDateTime now = LocalDateTime.now();
        List<Contract> contractsToComplete = contractRepository.findActiveContractsWithEndDateBefore(now);

        if (contractsToComplete.isEmpty()) {
            return;
        }

        for (Contract contract : contractsToComplete) {
            contract.complete();
        }
        contractRepository.saveAll(contractsToComplete);
        contractsToComplete.forEach(kafkaProducer::publishContractCompleted);
    }

    @Transactional
    @Override
    public ContractDto updateContract(Long userId, Long contractId, UpdateContractRequest request) {
        Contract contract = contractRepository
                .getContractByIdAndClientId(new ContractId(contractId), new ClientId(userId))
                .orElseThrow(() -> new NotFoundException("Contract not found"));

        RentalPeriod newPeriod = RentalPeriod.of(request.dataStart(), request.dataEnd());

        if (!rentalDomainService.isCarAvailableForRental(contract.getCarId(), newPeriod, contract.getId())) {
            throw new CarUnavailableOnDatesException("Car is not available for the new dates");
        }

        Money dailyRate = Money.rubles(request.dailyRate());
        contract.updateDates(newPeriod, dailyRate);
        Contract updated = contractRepository.save(contract);

        return getUserContract(updated.getId().value(), userId);
    }

    @Transactional
    @Override
    public ContractDto createContract(Long userId, CreateContractRequest request, BigDecimal dailyRate) {
        ClientId clientId = new ClientId(userId);
        log.info("Creating contract for clientId: {}", clientId.value());

        if (!identityPort.isClientVerified(clientId)) {
            throw new EmailNotVerifiedException("Client must verify email and documents");
        }

        if (!identityPort.isClientActive(clientId)) {
            throw new BannedClientAccessException("Client account is not active");
        }

        log.info("Client {} is verified and active", clientId.value());

        CarId carId = new CarId(request.carId());
        RentalPeriod period = RentalPeriod.of(request.dataStart(), request.dataEnd());

        log.info("Creating contract for carId: {}, period: {} to {}", carId.value(), period.getStartDate(), period.getEndDate());

        if (!rentalDomainService.isCarAvailableForRental(carId, period, null)) {
            throw new CarUnavailableOnDatesException("Car is not available for selected dates");
        }

        Money money = Money.rubles(dailyRate);
        Contract contract = Contract.create(clientId, carId, period, money);
        Contract saved = contractRepository.save(contract);

        log.info("Created contract with id: {}", saved.getId() == null ? "null" : saved.getId().value());
        kafkaProducer.publishContractCreated(saved);
        return getUserContract(saved.getId().value(), userId);
    }

    @Override
    public ContractDto getUserContract(Long contractId, Long userId) {
        Contract contract = contractRepository.getContractByIdAndClientId(
                        new ContractId(contractId), new ClientId(userId))
                .orElseThrow(() -> new NotFoundException("Contract not found"));
        return contractMapper.toDto(contract);
    }

    @Override
    public Page<ContractDto> getAllContractsByClientId(ClientId clientId, Pageable pageable) {
        return contractRepository.findByClientId(clientId, pageable).map(contractMapper::toDto);
    }

    @Override
    public Page<ContractDto> getAllContractsByAdmin(Pageable pageable, FilterContractRequest filter) {
        RentalStateType status = filter.status() != null ? RentalStateType.valueOf(filter.status()) : null;
        CarId carId = filter.idCar() != null ? new CarId(filter.idCar()) : null;
        ClientId clientId = filter.idUser() != null ? new ClientId(filter.idUser()) : null;

        // brand/bodyType/carClass are accepted in FilterContractRequest but not applied at DB level:
        // cross-context joins will be added via it-user-rental-adapter (E11) and BFF facade (E12).
        Page<Contract> contracts = contractRepository.findAllByFilter(status, clientId, carId, pageable);

        return contracts.map(contractMapper::toDto);
    }

    @Override
    public ContractDto getContractByIdForAdmin(Long contractId) {
        Contract contract = contractRepository.findById(new ContractId(contractId))
                .orElseThrow(() -> new NotFoundException("Contract not found"));
        return contractMapper.toDto(contract);
    }
}
