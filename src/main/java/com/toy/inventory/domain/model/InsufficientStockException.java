package com.toy.inventory.domain.model;

public class InsufficientStockException extends RuntimeException {

    private final ProductId productId;
    private final int requestedQuantity;
    private final int availableStock;

    public InsufficientStockException(ProductId productId, int requestedQuantity, int availableStock) {
        super("Insufficient stock for product: " + productId.value()
                + ", requested: " + requestedQuantity
                + ", available: " + availableStock);
        this.productId = productId;
        this.requestedQuantity = requestedQuantity;
        this.availableStock = availableStock;
    }

    public ProductId getProductId() {
        return productId;
    }

    public int getRequestedQuantity() {
        return requestedQuantity;
    }

    public int getAvailableStock() {
        return availableStock;
    }
}
