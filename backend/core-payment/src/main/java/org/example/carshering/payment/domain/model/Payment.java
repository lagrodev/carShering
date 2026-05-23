package org.example.carshering.payment.domain.model;

import lombok.Getter;
import org.example.carshering.common.domain.valueobject.Money;
import org.example.carshering.payment.domain.valueobject.PaymentId;
import org.example.carshering.payment.domain.valueobject.PaymentStatus;

import java.time.Instant;

@Getter
public class Payment {

    private final PaymentId id;
    private final Long contractId;
    private final Money amount;
    private PaymentStatus status;
    private String externalId;
    private Instant processedAt;
    private Instant refundedAt;
    private final Instant createdAt;

    public static Payment create(Long contractId, Money amount) {
        return new Payment(null, contractId, amount,
                PaymentStatus.PENDING, null, null, null, Instant.now());
    }

    private Payment(PaymentId id, Long contractId, Money amount, PaymentStatus status,
                    String externalId, Instant processedAt, Instant refundedAt, Instant createdAt) {
        this.id = id;
        this.contractId = contractId;
        this.amount = amount;
        this.status = status;
        this.externalId = externalId;
        this.processedAt = processedAt;
        this.refundedAt = refundedAt;
        this.createdAt = createdAt;
    }

    public static Payment restore(PaymentId id, Long contractId, Money amount, PaymentStatus status,
                                  String externalId, Instant processedAt, Instant refundedAt, Instant createdAt) {
        return new Payment(id, contractId, amount, status, externalId, processedAt, refundedAt, createdAt);
    }

    public void process() {
        this.status = PaymentStatus.PROCESSED;
        this.processedAt = Instant.now();
    }

    public void fail() {
        this.status = PaymentStatus.FAILED;
    }

    public void refund() {
        this.status = PaymentStatus.REFUNDED;
        this.refundedAt = Instant.now();
    }
}
