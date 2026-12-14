package com.freshmart.repository;

import com.freshmart.model.Product;
import com.freshmart.model.ProductCategory;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Stores products in a TreeMap keyed by product ID: look-up by ID is O(log n)
 * and listing always comes out sorted by ID without an extra sort step.
 */
public class ProductRepository extends InMemoryRepository<Product> {

    @Override
    protected Map<String, Product> createStore() {
        return new TreeMap<>();
    }

    @Override
    protected String getId(Product product) {
        return product.getProductId();
    }

    /** All products of one category, in ID order. */
    public List<Product> findByCategory(ProductCategory category) {
        List<Product> result = new ArrayList<>();
        for (Product product : store.values()) {
            if (product.getCategory() == category) {
                result.add(product);
            }
        }
        return result;
    }

    /**
     * Groups every product by category in a single pass. EnumMap keeps the
     * categories in their declared order and is backed by a small array.
     * Every category appears, even when it has no products.
     */
    public Map<ProductCategory, List<Product>> groupByCategory() {
        Map<ProductCategory, List<Product>> groups = new EnumMap<>(ProductCategory.class);
        for (ProductCategory category : ProductCategory.values()) {
            groups.put(category, new ArrayList<>());
        }
        for (Product product : store.values()) {
            groups.get(product.getCategory()).add(product);
        }
        return groups;
    }
}
