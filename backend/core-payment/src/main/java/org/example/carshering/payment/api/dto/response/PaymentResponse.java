package org.example.carshering.payment.api.dto.response;

import org.example.carshering.payment.domain.valueobject.PaymentStatus;

import java.math.BigDecimal;
import java.time.Instant;

public record PaymentResponse(
        Long paymentId,
        Long contractId,
        BigDecimal amount,
        String currency,
        PaymentStatus status,
        Instant processedAt
) {}
