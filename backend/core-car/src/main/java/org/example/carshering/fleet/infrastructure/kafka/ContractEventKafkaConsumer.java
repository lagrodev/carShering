package org.example.carshering.fleet.infrastructure.kafka;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.carshering.common.domain.valueobject.CarId;
import org.example.carshering.common.kafka.KafkaTopics;
import org.example.carshering.common.kafka.message.ContractEventMessage;
import org.example.carshering.fleet.domain.model.CarDomain;
import org.example.carshering.fleet.domain.valueobject.CarStateType;
import org.example.carshering.fleet.repository.CarDomainRepository;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Slf4j
@RequiredArgsConstructor
public class ContractEventKafkaConsumer {

    private final CarDomainRepository carRepository;

    @KafkaListener(topics = KafkaTopics.CONTRACT_EVENTS, groupId = "car-service")
    @Transactional
    public void onContractEvent(ContractEventMessage msg) {
        switch (msg.eventType()) {
            case CREATED -> handleCreated(msg);
            case COMPLETED -> handleCompleted(msg);
            case CANCELLED -> handleCancelled(msg);
            case CONFIRMED -> { /* car state not affected by payment confirmation */ }
        }
    }

    private void handleCreated(ContractEventMessage msg) {
        log.info("ContractEvent[CREATED]: contractId={} carId={}", msg.contractId(), msg.carId());
        CarDomain car = carRepository.findById(new CarId(msg.carId()));
        if (car == null) {
            log.warn("Car {} not found, skipping reserve", msg.carId());
            return;
        }
        if (car.getState() != CarStateType.AVAILABLE) {
            log.warn("Car {} is in state {}, cannot reserve — skipping", msg.carId(), car.getState());
            return;
        }
        car.reserve();
        carRepository.save(car);
        log.info("Car {} reserved (CONFIRMED) for contract {}", msg.carId(), msg.contractId());
    }

    private void handleCompleted(ContractEventMessage msg) {
        log.info("ContractEvent[COMPLETED]: contractId={} carId={}", msg.contractId(), msg.carId());
        CarDomain car = carRepository.findById(new CarId(msg.carId()));
        if (car == null) {
            log.warn("Car {} not found, skipping return", msg.carId());
            return;
        }
        car.returnFromRental();
        carRepository.save(car);
        log.info("Car {} returned to AVAILABLE after contract {} completed", msg.carId(), msg.contractId());
    }

    private void handleCancelled(ContractEventMessage msg) {
        log.info("ContractEvent[CANCELLED]: contractId={} carId={} cancelledBy={}",
                msg.contractId(), msg.carId(), msg.cancelledBy());
        CarDomain car = carRepository.findById(new CarId(msg.carId()));
        if (car == null) {
            log.warn("Car {} not found, skipping return", msg.carId());
            return;
        }
        car.returnFromRental();
        carRepository.save(car);
        log.info("Car {} returned to AVAILABLE after contract {} cancelled", msg.carId(), msg.contractId());
    }
}
