package org.example.carshering.common.kafka.message;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;

public record ContractEventMessage(
        ContractEventType eventType,
        Long contractId,
        Long clientId,
        Long carId,
        LocalDateTime startDate,
        LocalDateTime endDate,
        BigDecimal totalAmount,
        String currency,
        String cancelledBy,
        Instant occurredAt
) {}
