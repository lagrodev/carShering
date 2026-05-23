package org.example.carshering.common.kafka.message;

import java.math.BigDecimal;
import java.time.Instant;

public record PaymentEventMessage(
        PaymentEventType eventType,
        Long paymentId,
        Long contractId,
        BigDecimal amount,
        String currency,
        String failureReason,
        Instant occurredAt
) {}
