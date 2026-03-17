package com.toy.inventory.infrastructure.kafka.producer;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.toy.inventory.infrastructure.kafka.event.InventoryDeductedEvent;
import com.toy.inventory.infrastructure.kafka.event.InventoryInsufficientEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class InventoryEventProducer {

    private static final String TOPIC_DEDUCTED = "inventory.deducted";
    private static final String TOPIC_INSUFFICIENT = "inventory.insufficient";

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    public void publishDeducted(InventoryDeductedEvent event) {
        kafkaTemplate.send(TOPIC_DEDUCTED, event.orderId(), toJson(event));
        log.info("Published InventoryDeductedEvent: orderId={}", event.orderId());
    }

    public void publishInsufficient(InventoryInsufficientEvent event) {
        kafkaTemplate.send(TOPIC_INSUFFICIENT, event.orderId(), toJson(event));
        log.info("Published InventoryInsufficientEvent: orderId={}", event.orderId());
    }

    private String toJson(Object event) {
        try {
            return objectMapper.writeValueAsString(event);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Failed to serialize kafka event", e);
        }
    }
}
