package org.example.carshering.payment.infrastructure.persistence.entity;

import jakarta.persistence.*;
import lombok.*;
import org.example.carshering.common.domain.valueobject.Money;
import org.example.carshering.payment.domain.valueobject.PaymentStatus;

import java.time.Instant;

@Entity
@Table(name = "payments", schema = "car_rental")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PaymentJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "contract_id", nullable = false)
    private Long contractId;

    @Embedded
    @AttributeOverrides({
            @AttributeOverride(name = "amount", column = @Column(name = "amount", nullable = false)),
            @AttributeOverride(name = "currencyCode", column = @Column(name = "currency", nullable = false))
    })
    private Money amount;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private PaymentStatus status;

    @Column(name = "external_id")
    private String externalId;

    @Column(name = "processed_at")
    private Instant processedAt;

    @Column(name = "refunded_at")
    private Instant refundedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
}
