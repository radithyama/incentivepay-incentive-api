package com.incentivepay.api.messaging;

import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
public class DisbursementEventPublisher {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public DisbursementEventPublisher(KafkaTemplate<String, Object> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    public void publishCompleted(DisbursementCompletedEvent event) {
        // Keyed by disbursementId so ledger-service/notification-service consumers
        // preserve per-disbursement ordering across partitions.
        kafkaTemplate.send(KafkaTopics.DISBURSEMENT_COMPLETED, event.disbursementId().toString(), event);
    }
}
