package org.example.carshering.payment.domain.event;

import org.example.carshering.common.domain.event.DomainEvent;

import java.time.Instant;

public record PaymentProcessedEvent(
        Long paymentId,
        Long contractId,
        Instant occurredOn
) implements DomainEvent {

    public PaymentProcessedEvent(Long paymentId, Long contractId) {
        this(paymentId, contractId, Instant.now());
    }
}
