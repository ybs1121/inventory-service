package com.toy.inventory.domain.model;

public record InventoryId(Long value) {
    public InventoryId {
        if (value == null || value <= 0) {
            throw new IllegalArgumentException("InventoryId must be positive");
        }
    }
}
