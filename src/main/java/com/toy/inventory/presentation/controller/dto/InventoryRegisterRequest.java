package com.toy.inventory.presentation.controller.dto;

public record InventoryRegisterRequest(
        String productId,
        int stock
) {}
