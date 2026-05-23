package org.example.carshering.payment.api.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

public record ProcessPaymentRequest(
        @NotNull Long contractId,
        @NotNull @Positive BigDecimal amount,
        String currency
) {}
