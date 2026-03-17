package com.toy.inventory.infrastructure.kafka.consumer;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.toy.inventory.application.service.InventoryService;
import com.toy.inventory.infrastructure.kafka.event.OrderCancelledEvent;
import com.toy.inventory.infrastructure.kafka.event.OrderCreatedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class OrderEventConsumer {

    private final InventoryService inventoryService;
    private final ObjectMapper objectMapper;

    @KafkaListener(topics = "order.created", groupId = "inventory-consumer-group")
    public void handleOrderCreated(String message) {
        OrderCreatedEvent event = fromJson(message, OrderCreatedEvent.class);
        log.info("Consumed OrderCreatedEvent: orderId={}", event.orderId());
        inventoryService.handleOrderCreated(event);
    }

    @KafkaListener(topics = "order.cancelled", groupId = "inventory-consumer-group")
    public void handleOrderCancelled(String message) {
        OrderCancelledEvent event = fromJson(message, OrderCancelledEvent.class);
        log.info("Consumed OrderCancelledEvent: orderId={}", event.orderId());
        inventoryService.handleOrderCancelled(event);
    }

    private <T> T fromJson(String message, Class<T> type) {
        try {
            return objectMapper.readValue(message, type);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("Failed to deserialize kafka event", e);
        }
    }
}
