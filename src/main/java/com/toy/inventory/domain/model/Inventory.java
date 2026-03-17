package com.toy.inventory.domain.model;

public class Inventory {

    private final InventoryId id;
    private final ProductId productId;
    private final int stock;

    private Inventory(InventoryId id, ProductId productId, int stock) {
        if (stock < 0) {
            throw new IllegalArgumentException("Stock cannot be negative");
        }
        this.id = id;
        this.productId = productId;
        this.stock = stock;
    }

    public static Inventory create(ProductId productId, int initialStock) {
        return new Inventory(null, productId, initialStock);
    }

    public static Inventory of(InventoryId id, ProductId productId, int stock) {
        return new Inventory(id, productId, stock);
    }

    public Inventory deduct(int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity to deduct must be positive");
        }
        if (this.stock < quantity) {
            throw new InsufficientStockException(productId, quantity, this.stock);
        }
        return new Inventory(this.id, this.productId, this.stock - quantity);
    }

    public Inventory restore(int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity to restore must be positive");
        }
        return new Inventory(this.id, this.productId, this.stock + quantity);
    }

    public InventoryId getId() {
        return id;
    }

    public ProductId getProductId() {
        return productId;
    }

    public int getStock() {
        return stock;
    }
}
