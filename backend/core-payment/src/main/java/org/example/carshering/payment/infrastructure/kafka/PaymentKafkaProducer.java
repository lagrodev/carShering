package org.example.carshering.payment.infrastructure.kafka;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.carshering.common.kafka.KafkaTopics;
import org.example.carshering.common.kafka.message.PaymentEventMessage;
import org.example.carshering.common.kafka.message.PaymentEventType;
import org.example.carshering.payment.domain.model.Payment;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Component
@Slf4j
@RequiredArgsConstructor
public class PaymentKafkaProducer {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public void publishPaymentProcessed(Payment payment) {
        var msg = new PaymentEventMessage(
                PaymentEventType.PROCESSED,
                payment.getId().value(),
                payment.getContractId(),
                payment.getAmount().getAmount(),
                payment.getAmount().getCurrencyCode(),
                null,
                Instant.now()
        );
        String key = String.valueOf(payment.getContractId());
        kafkaTemplate.send(KafkaTopics.PAYMENT_EVENTS, key, msg);
        log.info("Published PAYMENT_EVENTS[PROCESSED] paymentId={} contractId={}", msg.paymentId(), msg.contractId());
    }

    public void publishPaymentFailed(Long contractId, String reason) {
        var msg = new PaymentEventMessage(
                PaymentEventType.FAILED,
                null,
                contractId,
                null,
                null,
                reason,
                Instant.now()
        );
        String key = String.valueOf(contractId);
        kafkaTemplate.send(KafkaTopics.PAYMENT_EVENTS, key, msg);
        log.warn("Published PAYMENT_EVENTS[FAILED] contractId={} reason={}", contractId, reason);
    }
}
