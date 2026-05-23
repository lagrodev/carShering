package org.example.carshering.payment.domain.event;

import org.example.carshering.common.domain.event.DomainEvent;

import java.time.Instant;

public record PaymentFailedEvent(
        Long contractId,
        String reason,
        Instant occurredOn
) implements DomainEvent {

    public PaymentFailedEvent(Long contractId, String reason) {
        this(contractId, reason, Instant.now());
    }
}
