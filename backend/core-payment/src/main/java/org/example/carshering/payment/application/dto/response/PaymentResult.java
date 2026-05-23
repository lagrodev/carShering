package org.example.carshering.payment.application.dto.response;

import org.example.carshering.common.domain.valueobject.Money;
import org.example.carshering.payment.domain.valueobject.PaymentStatus;

import java.time.Instant;

public record PaymentResult(
        Long paymentId,
        Money amount,
        PaymentStatus status,
        Instant processedAt
) {
    public static PaymentResult success(Long paymentId, Money amount, Instant processedAt) {
        return new PaymentResult(paymentId, amount, PaymentStatus.PROCESSED, processedAt);
    }
}
