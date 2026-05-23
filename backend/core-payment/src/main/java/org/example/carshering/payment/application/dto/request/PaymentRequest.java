package org.example.carshering.payment.application.dto.request;

import org.example.carshering.common.domain.valueobject.Money;

public record PaymentRequest(Long contractId, Money amount) {}
