package org.example.carshering.payment.domain.valueobject;

import java.util.Objects;

public record PaymentId(Long value) {
    public PaymentId {
        Objects.requireNonNull(value, "PaymentId cannot be null");
    }
}
