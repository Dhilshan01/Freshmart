package com.freshmart.model;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Temporary basket a customer fills before checkout.
 * A LinkedHashMap keyed by product ID gives O(1) look-up so adding the same
 * product twice merges into one line, while still listing items in the order added.
 */
public class ShoppingCart {

    private final Map<String, CartItem> items = new LinkedHashMap<>();

    /** Adds a quantity of a product, merging with an existing line for the same product. */
    public void addItem(Product product, int quantity) {
        CartItem existing = items.get(product.getProductId());
        if (existing == null) {
            items.put(product.getProductId(), new CartItem(product, quantity));
        } else {
            existing.setQuantity(existing.getQuantity() + quantity);
        }
    }

    /** Replaces the quantity of an existing line. */
    public void updateQuantity(String productId, int quantity) {
        CartItem item = items.get(productId);
        if (item != null) {
            item.setQuantity(quantity);
        }
    }

    /** Removes a line; returns false if the product was not in the cart. */
    public boolean removeItem(String productId) {
        return items.remove(productId) != null;
    }

    public CartItem getItem(String productId) {
        return items.get(productId);
    }

    /** Current quantity of a product already in the cart (0 if absent). */
    public int quantityOf(String productId) {
        CartItem item = items.get(productId);
        return item == null ? 0 : item.getQuantity();
    }

    public List<CartItem> getItems() {
        return new ArrayList<>(items.values());
    }

    public BigDecimal getSubtotal() {
        BigDecimal total = BigDecimal.ZERO;
        for (CartItem item : items.values()) {
            total = total.add(item.getLineTotal());
        }
        return total;
    }

    public boolean isEmpty() { return items.isEmpty(); }
    public int size() { return items.size(); }
    public void clear() { items.clear(); }
}
