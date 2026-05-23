package org.example.carshering.adapter.payment;

import lombok.RequiredArgsConstructor;
import org.example.carshering.common.domain.valueobject.Money;
import org.example.carshering.payment.application.dto.request.PaymentRequest;
import org.example.carshering.payment.application.service.PaymentApplicationService;
import org.example.carshering.rental.application.port.PaymentPort;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class PaymentAdapter implements PaymentPort {

    private final PaymentApplicationService paymentService;

    @Override
    public void requestPayment(Long contractId, Money amount) {
        paymentService.processPayment(new PaymentRequest(contractId, amount));
    }
}
