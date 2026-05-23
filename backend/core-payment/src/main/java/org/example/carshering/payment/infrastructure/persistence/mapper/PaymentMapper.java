package org.example.carshering.payment.infrastructure.persistence.mapper;

import org.example.carshering.payment.domain.model.Payment;
import org.example.carshering.payment.domain.valueobject.PaymentId;
import org.example.carshering.payment.infrastructure.persistence.entity.PaymentJpaEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public abstract class PaymentMapper {

    @Mapping(source = "id.value", target = "id")
    public abstract PaymentJpaEntity toEntity(Payment payment);

    public Payment toDomain(PaymentJpaEntity entity) {
        if (entity == null) return null;
        return Payment.restore(
                entity.getId() != null ? new PaymentId(entity.getId()) : null,
                entity.getContractId(),
                entity.getAmount(),
                entity.getStatus(),
                entity.getExternalId(),
                entity.getProcessedAt(),
                entity.getRefundedAt(),
                entity.getCreatedAt()
        );
    }
}
