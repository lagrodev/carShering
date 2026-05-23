package org.example.carshering.rental.application.port;

import org.example.carshering.common.domain.valueobject.Money;

public interface PaymentPort {
    void requestPayment(Long contractId, Money amount);
}
