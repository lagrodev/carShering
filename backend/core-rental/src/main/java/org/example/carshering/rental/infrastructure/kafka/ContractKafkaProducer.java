package org.example.carshering.rental.infrastructure.kafka;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.carshering.common.kafka.KafkaTopics;
import org.example.carshering.common.kafka.message.ContractEventMessage;
import org.example.carshering.common.kafka.message.ContractEventType;
import org.example.carshering.rental.domain.model.Contract;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Component
@Slf4j
@RequiredArgsConstructor
public class ContractKafkaProducer {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public void publishContractCreated(Contract contract) {
        var msg = new ContractEventMessage(
                ContractEventType.CREATED,
                contract.getId().value(),
                contract.getClientId().value(),
                contract.getCarId().value(),
                contract.getRentalPeriod().getStartDate(),
                contract.getRentalPeriod().getEndDate(),
                contract.getTotalCost().getAmount(),
                contract.getTotalCost().getCurrencyCode(),
                null,
                Instant.now()
        );
        String key = String.valueOf(contract.getCarId().value());
        kafkaTemplate.send(KafkaTopics.CONTRACT_EVENTS, key, msg);
        log.info("Published CONTRACT_EVENTS[CREATED] contractId={} carId={}", msg.contractId(), msg.carId());
    }

    public void publishContractConfirmed(Contract contract) {
        var msg = new ContractEventMessage(
                ContractEventType.CONFIRMED,
                contract.getId().value(),
                contract.getClientId().value(),
                contract.getCarId().value(),
                null,
                null,
                contract.getTotalCost().getAmount(),
                contract.getTotalCost().getCurrencyCode(),
                null,
                Instant.now()
        );
        String key = String.valueOf(contract.getId().value());
        kafkaTemplate.send(KafkaTopics.CONTRACT_EVENTS, key, msg);
        log.info("Published CONTRACT_EVENTS[CONFIRMED] contractId={}", msg.contractId());
    }

    public void publishContractCompleted(Contract contract) {
        var msg = new ContractEventMessage(
                ContractEventType.COMPLETED,
                contract.getId().value(),
                contract.getClientId().value(),
                contract.getCarId().value(),
                null,
                null,
                null,
                null,
                null,
                Instant.now()
        );
        String key = String.valueOf(contract.getCarId().value());
        kafkaTemplate.send(KafkaTopics.CONTRACT_EVENTS, key, msg);
        log.info("Published CONTRACT_EVENTS[COMPLETED] contractId={} carId={}", msg.contractId(), msg.carId());
    }

    public void publishContractCancelled(Contract contract, String cancelledBy) {
        var msg = new ContractEventMessage(
                ContractEventType.CANCELLED,
                contract.getId().value(),
                contract.getClientId().value(),
                contract.getCarId().value(),
                null,
                null,
                contract.getTotalCost().getAmount(),
                contract.getTotalCost().getCurrencyCode(),
                cancelledBy,
                Instant.now()
        );
        String key = String.valueOf(contract.getCarId().value());
        kafkaTemplate.send(KafkaTopics.CONTRACT_EVENTS, key, msg);
        log.info("Published CONTRACT_EVENTS[CANCELLED] contractId={} cancelledBy={}", msg.contractId(), cancelledBy);
    }
}
