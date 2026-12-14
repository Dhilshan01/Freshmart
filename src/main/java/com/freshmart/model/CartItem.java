package com.freshmart.model;

import java.math.BigDecimal;

/** One line in a customer's shopping cart: a live product reference and a quantity. */
public class CartItem {

    private final Product product;
    private int quantity;

    public CartItem(Product product, int quantity) {
        this.product = product;
        this.quantity = quantity;
    }

    /** Line value using the product's current price. */
    public BigDecimal getLineTotal() {
        return product.getUnitPrice().multiply(BigDecimal.valueOf(quantity));
    }

    public Product getProduct() { return product; }
    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }
}
