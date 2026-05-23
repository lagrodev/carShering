package org.example.carshering.payment.domain.repository;

import org.example.carshering.payment.domain.model.Payment;
import org.example.carshering.payment.domain.valueobject.PaymentId;

import java.util.Optional;

public interface PaymentDomainRepository {
    Payment save(Payment payment);
    Optional<Payment> findById(PaymentId paymentId);
    Optional<Payment> findByContractId(Long contractId);
}
