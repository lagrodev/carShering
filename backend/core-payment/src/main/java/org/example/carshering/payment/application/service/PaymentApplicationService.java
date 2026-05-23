package org.example.carshering.payment.application.service;

import org.example.carshering.payment.application.dto.request.PaymentRequest;
import org.example.carshering.payment.application.dto.response.PaymentResult;

public interface PaymentApplicationService {
    PaymentResult processPayment(PaymentRequest request);
}
