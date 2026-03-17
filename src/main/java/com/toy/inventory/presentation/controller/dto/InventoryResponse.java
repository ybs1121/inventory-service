package com.toy.inventory.presentation.controller.dto;

import com.toy.inventory.domain.model.Inventory;

public record InventoryResponse(
        String productId,
        int stock
) {
    public static InventoryResponse from(Inventory inventory) {
        return new InventoryResponse(
                inventory.getProductId().value(),
                inventory.getStock()
        );
    }
}
