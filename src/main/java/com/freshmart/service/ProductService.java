package com.freshmart.service;

import com.freshmart.exception.BusinessRuleException;
import com.freshmart.exception.NotFoundException;
import com.freshmart.exception.ValidationException;
import com.freshmart.model.Order;
import com.freshmart.model.OrderItem;
import com.freshmart.model.Product;
import com.freshmart.model.ProductCategory;
import com.freshmart.model.StockStatus;
import com.freshmart.repository.OrderRepository;
import com.freshmart.repository.ProductRepository;
import com.freshmart.util.IdGenerator;
import com.freshmart.util.SortUtil;
import com.freshmart.util.Validator;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * Product catalogue and inventory operations: administrator CRUD and stock
 * management, plus customer browsing and searching.
 */
public class ProductService {

    private final ProductRepository productRepository;
    private final OrderRepository orderRepository;
    private final IdGenerator idGenerator;

    public ProductService(ProductRepository productRepository, OrderRepository orderRepository,
                          IdGenerator idGenerator) {
        this.productRepository = productRepository;
        this.orderRepository = orderRepository;
        this.idGenerator = idGenerator;
    }

    // ------------------------------------------------------------------ administrator functions

    /** Adds a new product after validating every field and rejecting duplicate names in a category. */
    public Product addProduct(String name, ProductCategory category, BigDecimal unitPrice, int stockQuantity) {
        String cleanName = Validator.productName(name);
        BigDecimal price = Validator.unitPrice(unitPrice);
        int quantity = Validator.stockQuantity(stockQuantity);
        if (category == null) {
            throw new ValidationException("Category is required.");
        }
        ensureNameIsUnique(cleanName, category, null);

        Product product = new Product(idGenerator.next("P", 3), cleanName, category, price, quantity);
        productRepository.save(product);
        return product;
    }

    /** Updates name, category and/or price. A null argument leaves that field unchanged. */
    public Product updateProduct(String productId, String newName, ProductCategory newCategory, BigDecimal newPrice) {
        Product product = getProduct(productId);
        String name = newName == null ? product.getName() : Validator.productName(newName);
        ProductCategory category = newCategory == null ? product.getCategory() : newCategory;
        BigDecimal price = newPrice == null ? product.getUnitPrice() : Validator.unitPrice(newPrice);
        ensureNameIsUnique(name, category, product.getProductId());

        product.setName(name);
        product.setCategory(category);
        product.setUnitPrice(price);
        return product;
    }

    /** Removes a product unless it is part of an order that is still being processed. */
    public Product removeProduct(String productId) {
        Product product = getProduct(productId);
        for (Order order : orderRepository.findActive()) {
            for (OrderItem item : order.getItems()) {
                if (item.getProductId().equals(product.getProductId())) {
                    throw new BusinessRuleException("Cannot remove " + product.getName()
                            + ": it is in active order " + order.getOrderId() + ".");
                }
            }
        }
        productRepository.deleteById(productId);
        return product;
    }

    /** Sets the stock quantity; the status is recalculated automatically. */
    public Product updateStockQuantity(String productId, int quantity) {
        Product product = getProduct(productId);
        product.setStockQuantity(Validator.stockQuantity(quantity));
        return product;
    }

    /**
     * Manually overrides the stock status (e.g. withdraw a batch). A product with
     * zero units cannot be marked In Stock or Low Stock, which would let it be ordered.
     */
    public Product updateStockStatus(String productId, StockStatus status) {
        Product product = getProduct(productId);
        if (product.getStockQuantity() == 0 && status != StockStatus.OUT_OF_STOCK) {
            throw new BusinessRuleException("A product with 0 units must stay Out of Stock. Update the quantity first.");
        }
        product.setStockStatus(status);
        return product;
    }

    /** Inventory grouped by category, every category present (used by the admin report). */
    public Map<ProductCategory, List<Product>> getInventoryByCategory() {
        return productRepository.groupByCategory();
    }

    // ------------------------------------------------------------------ customer functions

    public Product getProduct(String productId) {
        return productRepository.findById(productId)
                .orElseThrow(() -> new NotFoundException("No product found with ID " + productId + "."));
    }

    public List<Product> getAllProducts() {
        return productRepository.findAll();
    }

    /** Products in one category, sorted with merge sort by the customer's chosen order. */
    public List<Product> browseByCategory(ProductCategory category, ProductSortOrder sortOrder) {
        return SortUtil.mergeSort(productRepository.findByCategory(category), sortOrder.getComparator());
    }

    /**
     * Searches by product ID or name. An exact ID match (O(log n) TreeMap look-up)
     * is returned on its own; otherwise a ranked name search is run.
     */
    public List<Product> search(String query) {
        if (query == null || query.trim().isEmpty()) {
            throw new ValidationException("Enter a product name or ID to search.");
        }
        String trimmed = query.trim();
        if (productRepository.existsById(trimmed)) {
            List<Product> single = new ArrayList<>();
            single.add(getProduct(trimmed));
            return single;
        }
        return searchByName(trimmed);
    }

    /**
     * Ranked, case-insensitive name search (linear scan, O(n * m)).
     * Rank 0 = exact name, 1 = name starts with query, 2 = a word starts with query,
     * 3 = query appears anywhere. Results are merge-sorted by rank, then name.
     */
    public List<Product> searchByName(String query) {
        String needle = query.trim().toLowerCase();
        List<RankedProduct> matches = new ArrayList<>();
        for (Product product : productRepository.findAll()) {
            int rank = rankMatch(product.getName().toLowerCase(), needle);
            if (rank >= 0) {
                matches.add(new RankedProduct(product, rank));
            }
        }
        Comparator<RankedProduct> byRankThenName = Comparator
                .comparingInt((RankedProduct r) -> r.rank)
                .thenComparing(r -> r.product.getName().toLowerCase());
        List<Product> result = new ArrayList<>();
        for (RankedProduct ranked : SortUtil.mergeSort(matches, byRankThenName)) {
            result.add(ranked.product);
        }
        return result;
    }

    /** Returns the match rank of a name for a query, or -1 when it does not match. */
    static int rankMatch(String name, String query) {
        if (name.equals(query)) {
            return 0;
        }
        if (name.startsWith(query)) {
            return 1;
        }
        if (name.contains(" " + query)) {
            return 2;
        }
        return name.contains(query) ? 3 : -1;
    }

    private void ensureNameIsUnique(String name, ProductCategory category, String ignoreId) {
        for (Product other : productRepository.findByCategory(category)) {
            boolean sameProduct = other.getProductId().equals(ignoreId);
            if (!sameProduct && other.getName().equalsIgnoreCase(name)) {
                throw new BusinessRuleException("A product named '" + name + "' already exists in " + category + ".");
            }
        }
    }

    /** Pairs a product with its search rank while sorting. */
    private static final class RankedProduct {
        private final Product product;
        private final int rank;

        private RankedProduct(Product product, int rank) {
            this.product = product;
            this.rank = rank;
        }
    }
}
