package com.toy.inventory.domain.repository;

import com.toy.inventory.domain.model.Inventory;
import com.toy.inventory.domain.model.ProductId;

import java.util.Optional;

public interface InventoryRepository {

    Inventory save(Inventory inventory);

    Optional<Inventory> findByProductId(ProductId productId);
}
