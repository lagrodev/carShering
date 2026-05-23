package org.example.carshering.rental.infrastructure.kafka;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.carshering.common.kafka.KafkaTopics;
import org.example.carshering.common.kafka.message.PaymentEventMessage;
import org.example.carshering.rental.application.service.ContractApplicationService;
import org.example.carshering.rental.domain.valueobject.ContractId;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@Slf4j
@RequiredArgsConstructor
public class PaymentEventKafkaConsumer {

    private final ContractApplicationService contractApplicationService;

    @KafkaListener(topics = KafkaTopics.PAYMENT_EVENTS, groupId = "rental-service")
    public void onPaymentEvent(PaymentEventMessage msg) {
        switch (msg.eventType()) {
            case PROCESSED -> {
                log.info("Payment processed: contractId={} paymentId={} amount={}",
                        msg.contractId(), msg.paymentId(), msg.amount());
            }
            case FAILED -> {
                log.warn("Payment failed: contractId={} reason={}", msg.contractId(), msg.failureReason());
                contractApplicationService.cancelContractByAdmin(new ContractId(msg.contractId()));
                log.info("Contract {} cancelled due to payment failure", msg.contractId());
            }
        }
    }
}
