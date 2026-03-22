package com.toy.inventory.application.service;

import com.toy.inventory.domain.model.Inventory;
import com.toy.inventory.domain.model.InsufficientStockException;
import com.toy.inventory.domain.model.ProductId;
import com.toy.inventory.domain.repository.InventoryRepository;
import com.toy.inventory.infrastructure.kafka.event.InventoryDeductedEvent;
import com.toy.inventory.infrastructure.kafka.event.InventoryInsufficientEvent;
import com.toy.inventory.infrastructure.kafka.event.OrderCancelledEvent;
import com.toy.inventory.infrastructure.kafka.event.OrderCreatedEvent;
import com.toy.inventory.infrastructure.outbox.OutboxEventSaver;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Slf4j
@Service
@RequiredArgsConstructor
public class InventoryService {

    private final InventoryRepository inventoryRepository;
    private final OutboxEventSaver outboxEventSaver;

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

    @Transactional
    public void handleOrderCreated(OrderCreatedEvent event) {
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
    public void handleOrderCancelled(OrderCancelledEvent event) {
        log.info("Handling OrderCancelledEvent: orderId={}, productId={}, quantity={}",
                event.orderId(), event.productId(), event.quantity());

        inventoryRepository.findByProductId(new ProductId(event.productId()))
                .ifPresent(inventory -> {
                    Inventory restored = inventory.restore(event.quantity());
                    inventoryRepository.save(restored);
                    log.info("Stock restored. orderId={}, productId={}", event.orderId(), event.productId());
                });
    }
}
