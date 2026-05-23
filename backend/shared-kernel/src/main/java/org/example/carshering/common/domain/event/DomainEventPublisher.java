package org.example.carshering.common.domain.event;

public interface DomainEventPublisher {
    void publish(DomainEvent event);
}
