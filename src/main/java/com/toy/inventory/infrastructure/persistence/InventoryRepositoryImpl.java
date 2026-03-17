package com.toy.inventory.infrastructure.persistence;

import com.toy.inventory.domain.model.Inventory;
import com.toy.inventory.domain.model.InventoryId;
import com.toy.inventory.domain.model.ProductId;
import com.toy.inventory.domain.repository.InventoryRepository;
import com.toy.inventory.infrastructure.persistence.entity.InventoryEntity;
import com.toy.inventory.infrastructure.persistence.jpa.InventoryJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class InventoryRepositoryImpl implements InventoryRepository {

    private final InventoryJpaRepository jpaRepository;

    @Override
    public Inventory save(Inventory inventory) {
        if (inventory.getId() == null) {
            InventoryEntity entity = new InventoryEntity(
                    inventory.getProductId().value(),
                    inventory.getStock()
            );
            InventoryEntity saved = jpaRepository.save(entity);
            return toDomain(saved);
        }

        InventoryEntity entity = jpaRepository.findById(inventory.getId().value())
                .orElseThrow(() -> new IllegalStateException("Inventory entity not found: " + inventory.getId().value()));
        entity.updateStock(inventory.getStock());
        return toDomain(jpaRepository.save(entity));
    }

    @Override
    public Optional<Inventory> findByProductId(ProductId productId) {
        return jpaRepository.findByProductId(productId.value())
                .map(this::toDomain);
    }

    private Inventory toDomain(InventoryEntity entity) {
        return Inventory.of(
                new InventoryId(entity.getId()),
                new ProductId(entity.getProductId()),
                entity.getStock()
        );
    }
}
