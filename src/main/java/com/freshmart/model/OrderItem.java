package com.freshmart.model;

import java.math.BigDecimal;

/**
 * One product line on a placed order. The name, category and unit price are
 * copied at the moment of ordering, so later price changes or product removal
 * never alter an invoice that has already been issued.
 */
public class OrderItem {

    private final Product product;          // kept so stock can be restored on cancellation
    private final String productId;
    private final String productName;
    private final ProductCategory category;
    private final BigDecimal unitPrice;
    private final int quantity;

    public OrderItem(Product product, int quantity) {
        this.product = product;
        this.productId = product.getProductId();
        this.productName = product.getName();
        this.category = product.getCategory();
        this.unitPrice = product.getUnitPrice();
        this.quantity = quantity;
    }

    /** Unit Price x Quantity (step 1 of the bill calculation, per line). */
    public BigDecimal getLineTotal() {
        return unitPrice.multiply(BigDecimal.valueOf(quantity));
    }

    public Product getProduct() { return product; }
    public String getProductId() { return productId; }
    public String getProductName() { return productName; }
    public ProductCategory getCategory() { return category; }
    public BigDecimal getUnitPrice() { return unitPrice; }
    public int getQuantity() { return quantity; }
}
