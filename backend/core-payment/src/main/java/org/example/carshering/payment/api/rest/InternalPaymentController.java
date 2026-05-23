package org.example.carshering.payment.api.rest;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.carshering.common.domain.valueobject.Money;
import org.example.carshering.payment.api.dto.request.ProcessPaymentRequest;
import org.example.carshering.payment.api.dto.response.PaymentResponse;
import org.example.carshering.payment.application.dto.request.PaymentRequest;
import org.example.carshering.payment.application.dto.response.PaymentResult;
import org.example.carshering.payment.application.service.PaymentApplicationService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/internal/payments")
@RequiredArgsConstructor
public class InternalPaymentController {

    private final PaymentApplicationService paymentService;

    @PostMapping("/process")
    public ResponseEntity<PaymentResponse> processPayment(@Valid @RequestBody ProcessPaymentRequest request) {
        String currency = request.currency() != null ? request.currency() : "RUB";
        Money amount = Money.of(request.amount(), currency);
        PaymentResult result = paymentService.processPayment(new PaymentRequest(request.contractId(), amount));
        return ResponseEntity.ok(new PaymentResponse(
                result.paymentId(),
                request.contractId(),
                result.amount().getAmount(),
                result.amount().getCurrencyCode(),
                result.status(),
                result.processedAt()
        ));
    }
}
