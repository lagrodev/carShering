package org.example.carshering.payment.application.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.carshering.payment.application.dto.request.PaymentRequest;
import org.example.carshering.payment.application.dto.response.PaymentResult;
import org.example.carshering.payment.application.service.PaymentApplicationService;
import org.example.carshering.payment.domain.model.Payment;
import org.example.carshering.payment.domain.repository.PaymentDomainRepository;
import org.example.carshering.payment.infrastructure.kafka.PaymentKafkaProducer;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Slf4j
@RequiredArgsConstructor
public class PaymentApplicationServiceImpl implements PaymentApplicationService {

    private final PaymentDomainRepository paymentRepository;
    private final PaymentKafkaProducer kafkaProducer;

    @Transactional
    @Override
    public PaymentResult processPayment(PaymentRequest request) {
        Payment payment = Payment.create(request.contractId(), request.amount());
        payment.process();
        Payment saved = paymentRepository.save(payment);

        log.info("Payment processed: paymentId={}, contractId={}, amount={}",
                saved.getId().value(), saved.getContractId(), saved.getAmount());

        kafkaProducer.publishPaymentProcessed(saved);

        return PaymentResult.success(saved.getId().value(), saved.getAmount(), saved.getProcessedAt());
    }
}
