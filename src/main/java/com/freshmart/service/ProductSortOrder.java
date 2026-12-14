package com.freshmart.service;

import com.freshmart.model.Product;

import java.util.Comparator;

/** Ways a customer can sort a product list while browsing. Each option carries its comparator. */
public enum ProductSortOrder {
    BY_ID("Product ID", Comparator.comparing(Product::getProductId)),
    BY_NAME("Name (A-Z)", Comparator.comparing((Product p) -> p.getName().toLowerCase())),
    PRICE_LOW_TO_HIGH("Price (low to high)", Comparator.comparing(Product::getUnitPrice)),
    PRICE_HIGH_TO_LOW("Price (high to low)", Comparator.comparing(Product::getUnitPrice).reversed());

    private final String label;
    private final Comparator<Product> comparator;

    ProductSortOrder(String label, Comparator<Product> comparator) {
        this.label = label;
        this.comparator = comparator;
    }

    public String getLabel() { return label; }
    public Comparator<Product> getComparator() { return comparator; }
}
