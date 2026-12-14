package com.freshmart.model;

import java.math.BigDecimal;

/**
 * A grocery or household item sold by FreshMart.
 * Stock quantity and stock status are kept together: changing the quantity
 * re-derives the status, while an administrator can still override the
 * status by hand (for example to withdraw a spoiled batch).
 */
public class Product {

    private final String productId;
    private String name;
    private ProductCategory category;
    private BigDecimal unitPrice;
    private int stockQuantity;
    private StockStatus stockStatus;

    public Product(String productId, String name, ProductCategory category,
                   BigDecimal unitPrice, int stockQuantity) {
        this.productId = productId;
        this.name = name;
        this.category = category;
        this.unitPrice = unitPrice;
        this.stockQuantity = stockQuantity;
        this.stockStatus = StockStatus.fromQuantity(stockQuantity);
    }

    /** Sets the quantity and recalculates the status from it. */
    public void setStockQuantity(int stockQuantity) {
        this.stockQuantity = stockQuantity;
        this.stockStatus = StockStatus.fromQuantity(stockQuantity);
    }

    /** Removes sold units; the caller has already checked that enough stock exists. */
    public void reduceStock(int quantity) {
        setStockQuantity(stockQuantity - quantity);
    }

    /** Puts units back, e.g. when an order is cancelled. */
    public void restoreStock(int quantity) {
        setStockQuantity(stockQuantity + quantity);
    }

    /** A product can be ordered only when its status is exactly In Stock (order rule 1). */
    public boolean isOrderable() {
        return stockStatus == StockStatus.IN_STOCK;
    }

    public String getProductId() { return productId; }
    public String getName() { return name; }
    public ProductCategory getCategory() { return category; }
    public BigDecimal getUnitPrice() { return unitPrice; }
    public int getStockQuantity() { return stockQuantity; }
    public StockStatus getStockStatus() { return stockStatus; }

    public void setName(String name) { this.name = name; }
    public void setCategory(ProductCategory category) { this.category = category; }
    public void setUnitPrice(BigDecimal unitPrice) { this.unitPrice = unitPrice; }
    /** Manual override used by administrators; the next quantity change recalculates it. */
    public void setStockStatus(StockStatus stockStatus) { this.stockStatus = stockStatus; }

    @Override
    public String toString() {
        return productId + " " + name + " (" + category + ")";
    }
}
