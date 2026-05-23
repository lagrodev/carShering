package org.example.carshering.common.domain.event;

import java.time.Instant;

public interface DomainEvent {
    Instant occurredOn();
}
