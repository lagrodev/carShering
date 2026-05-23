package org.example.carshering.payment.infrastructure.persistence.adapter;

import lombok.RequiredArgsConstructor;
import org.example.carshering.payment.domain.model.Payment;
import org.example.carshering.payment.domain.repository.PaymentDomainRepository;
import org.example.carshering.payment.domain.valueobject.PaymentId;
import org.example.carshering.payment.infrastructure.persistence.mapper.PaymentMapper;
import org.example.carshering.payment.infrastructure.persistence.repository.PaymentJpaRepository;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
@RequiredArgsConstructor
public class PaymentRepositoryAdapter implements PaymentDomainRepository {

    private final PaymentJpaRepository jpaRepository;
    private final PaymentMapper mapper;

    @Override
    public Payment save(Payment payment) {
        return mapper.toDomain(jpaRepository.save(mapper.toEntity(payment)));
    }

    @Override
    public Optional<Payment> findById(PaymentId paymentId) {
        return jpaRepository.findById(paymentId.value()).map(mapper::toDomain);
    }

    @Override
    public Optional<Payment> findByContractId(Long contractId) {
        return jpaRepository.findByContractId(contractId).map(mapper::toDomain);
    }
}
