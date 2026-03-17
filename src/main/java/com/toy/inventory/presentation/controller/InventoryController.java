package com.toy.inventory.presentation.controller;

import com.toy.inventory.application.service.InventoryService;
import com.toy.inventory.domain.model.Inventory;
import com.toy.inventory.presentation.controller.dto.InventoryRegisterRequest;
import com.toy.inventory.presentation.controller.dto.InventoryResponse;
import com.toy.inventory.presentation.controller.dto.StockAdjustRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/inventories")
@RequiredArgsConstructor
public class InventoryController {

    private final InventoryService inventoryService;

    @PostMapping
    public ResponseEntity<InventoryResponse> register(@RequestBody InventoryRegisterRequest request) {
        Inventory inventory = inventoryService.register(request.productId(), request.stock());
        return ResponseEntity.ok(InventoryResponse.from(inventory));
    }

    @GetMapping("/{productId}")
    public ResponseEntity<InventoryResponse> getInventory(@PathVariable String productId) {
        Inventory inventory = inventoryService.findByProductId(productId);
        return ResponseEntity.ok(InventoryResponse.from(inventory));
    }

    @PatchMapping("/{productId}/stock")
    public ResponseEntity<Void> adjustStock(
            @PathVariable String productId,
            @RequestBody StockAdjustRequest request) {
        inventoryService.adjustStock(productId, request.stock());
        return ResponseEntity.ok().build();
    }
}
