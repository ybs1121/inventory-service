package com.toy.inventory.application.service;

import com.toy.inventory.domain.model.Inventory;
import com.toy.inventory.domain.model.InsufficientStockException;
import com.toy.inventory.domain.model.ProductId;
import com.toy.inventory.domain.repository.InventoryRepository;
import com.toy.inventory.infrastructure.idempotency.ProcessedEvent;
import com.toy.inventory.infrastructure.idempotency.ProcessedEventRepository;
import com.toy.inventory.infrastructure.kafka.event.InventoryDeductedEvent;
import com.toy.inventory.infrastructure.kafka.event.InventoryInsufficientEvent;
import com.toy.inventory.infrastructure.kafka.event.OrderCancelledEvent;
import com.toy.inventory.infrastructure.kafka.event.OrderCreatedEvent;
import com.toy.inventory.infrastructure.outbox.OutboxEventSaver;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Slf4j
@Service
@RequiredArgsConstructor
public class InventoryService {

    private final InventoryRepository inventoryRepository;
    private final OutboxEventSaver outboxEventSaver;
    private final ProcessedEventRepository processedEventRepository;

    @Transactional
    public Inventory register(String productId, int initialStock) {
        Inventory inventory = Inventory.create(new ProductId(productId), initialStock);
        return inventoryRepository.save(inventory);
    }

    @Transactional(readOnly = true)
    public Inventory findByProductId(String productId) {
        return inventoryRepository.findByProductId(new ProductId(productId))
                .orElseThrow(() -> new IllegalArgumentException("Inventory not found for product: " + productId));
    }

    @Transactional
    public void adjustStock(String productId, int stock) {
        Inventory inventory = inventoryRepository.findByProductId(new ProductId(productId))
                .orElseThrow(() -> new IllegalArgumentException("Inventory not found for product: " + productId));
        Inventory adjusted = Inventory.of(inventory.getId(), inventory.getProductId(), stock);
        inventoryRepository.save(adjusted);
    }

    /**
     * 멱등성: processed_events INSERT(eventId 유니크)를 비즈니스 처리 전에 시도.
     * 같은 eventId가 다시 오면 유니크 위반 → skip.
     * 비즈니스 처리 실패 시 트랜잭션 롤백 → processed_events도 롤백 → 재처리 가능.
     */
    @Transactional
    public void handleOrderCreated(OrderCreatedEvent event, String eventId) {
        if (!markProcessed(eventId, "order.created")) return;

        log.info("Handling OrderCreatedEvent: orderId={}, productId={}, quantity={}",
                event.orderId(), event.productId(), event.quantity());

        inventoryRepository.findByProductId(new ProductId(event.productId()))
                .ifPresentOrElse(
                        inventory -> {
                            try {
                                Inventory deducted = inventory.deduct(event.quantity());
                                inventoryRepository.save(deducted);
                                outboxEventSaver.save("inventory.deducted", event.orderId(),
                                        new InventoryDeductedEvent(
                                                event.orderId(),
                                                event.productId(),
                                                event.quantity(),
                                                LocalDateTime.now()
                                        ));
                                log.info("Stock deducted successfully. orderId={}", event.orderId());
                            } catch (InsufficientStockException e) {
                                outboxEventSaver.save("inventory.insufficient", event.orderId(),
                                        new InventoryInsufficientEvent(
                                                event.orderId(),
                                                event.productId(),
                                                event.quantity(),
                                                e.getAvailableStock(),
                                                LocalDateTime.now()
                                        ));
                                log.warn("Insufficient stock. orderId={}, available={}", event.orderId(), e.getAvailableStock());
                            }
                        },
                        () -> {
                            outboxEventSaver.save("inventory.insufficient", event.orderId(),
                                    new InventoryInsufficientEvent(
                                            event.orderId(),
                                            event.productId(),
                                            event.quantity(),
                                            0,
                                            LocalDateTime.now()
                                    ));
                            log.warn("Inventory not found for product: {}", event.productId());
                        }
                );
    }

    @Transactional
    public void handleOrderCancelled(OrderCancelledEvent event, String eventId) {
        if (!markProcessed(eventId, "order.cancelled")) return;

        log.info("Handling OrderCancelledEvent: orderId={}, productId={}, quantity={}",
                event.orderId(), event.productId(), event.quantity());

        inventoryRepository.findByProductId(new ProductId(event.productId()))
                .ifPresent(inventory -> {
                    Inventory restored = inventory.restore(event.quantity());
                    inventoryRepository.save(restored);
                    log.info("Stock restored. orderId={}, productId={}", event.orderId(), event.productId());
                });
    }

    /**
     * eventId 기반으로 중복 여부를 판단한다.
     * INSERT 성공 → 처음 처리되는 이벤트 (true 반환)
     * 유니크 위반 → 이미 처리된 이벤트 (false 반환)
     */
    private boolean markProcessed(String eventId, String topic) {
        try {
            processedEventRepository.saveAndFlush(new ProcessedEvent(eventId, topic));
            return true;
        } catch (DataIntegrityViolationException e) {
            log.warn("Duplicate event detected, skipping. eventId={}, topic={}", eventId, topic);
            return false;
        }
    }
}
