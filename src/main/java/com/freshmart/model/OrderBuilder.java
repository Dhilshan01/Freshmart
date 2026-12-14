package com.freshmart.model;

import com.freshmart.billing.BillingService;
import com.freshmart.exception.BusinessRuleException;
import com.freshmart.exception.ValidationException;
import com.freshmart.state.PlacedState;
import com.freshmart.util.MoneyUtil;
import com.freshmart.util.Validator;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * Builder pattern: assembles a delivery order step by step (customer, products and
 * quantities, delivery date, time slot) and only creates the Order in {@link #build}
 * after every order rule has passed. The new order always starts in the Placed state.
 *
 * <pre>
 * Order order = new OrderBuilder(billing, clock, isListed)
 *         .forCustomer(customer)
 *         .fromCart(cart)
 *         .deliveryDate(date)
 *         .timeSlot(DeliveryTimeSlot.MORNING)
 *         .build(() -> ids.next("ORD-", 4));
 * </pre>
 */
public class OrderBuilder {

    /** Customers may book delivery at most this many days ahead (assumption). */
    public static final int MAX_DAYS_AHEAD = 14;

    private final BillingService billingService;
    private final Clock clock;
    private final Predicate<String> isProductListed;

    private Customer customer;
    /** Product -> quantity, in the order added; adding a product again increases its quantity. */
    private final Map<Product, Integer> quantities = new LinkedHashMap<>();
    private LocalDate deliveryDate;
    private DeliveryTimeSlot timeSlot;

    /**
     * @param isProductListed tells the builder whether a product ID is still in the catalogue
     */
    public OrderBuilder(BillingService billingService, Clock clock, Predicate<String> isProductListed) {
        this.billingService = billingService;
        this.clock = clock;
        this.isProductListed = isProductListed;
    }

    public OrderBuilder forCustomer(Customer customer) {
        this.customer = customer;
        return this;
    }

    public OrderBuilder addItem(Product product, int quantity) {
        quantities.merge(product, quantity, Integer::sum);
        return this;
    }

    /** Copies every line of a shopping cart into the order being built. */
    public OrderBuilder fromCart(ShoppingCart cart) {
        if (cart != null) {
            for (CartItem item : cart.getItems()) {
                addItem(item.getProduct(), item.getQuantity());
            }
        }
        return this;
    }

    public OrderBuilder deliveryDate(LocalDate deliveryDate) {
        this.deliveryDate = deliveryDate;
        return this;
    }

    public OrderBuilder timeSlot(DeliveryTimeSlot timeSlot) {
        this.timeSlot = timeSlot;
        return this;
    }

    /**
     * Checks every order rule, then creates the order in the Placed state with its bill.
     * The ID supplier is only called once all checks pass, so failed orders never use up an ID.
     *
     * @throws ValidationException   when a required part is missing
     * @throws BusinessRuleException when an order rule is broken
     */
    public Order build(Supplier<String> orderIdSupplier) {
        if (customer == null) {
            throw new ValidationException("An order needs a customer.");
        }
        // Rule: at least one product
        if (quantities.isEmpty()) {
            throw new BusinessRuleException("Your cart is empty. Add at least one product to place an order.");
        }
        // Rule: delivery date and time slot must be chosen; no same-day delivery
        validateDeliveryDate(deliveryDate, clock);
        if (timeSlot == null) {
            throw new ValidationException("Please choose a delivery time slot.");
        }
        // Rule: every product must still be sold, be In Stock and have enough units
        for (Map.Entry<Product, Integer> line : quantities.entrySet()) {
            Product product = line.getKey();
            int quantity = Validator.orderQuantity(line.getValue());
            if (!isProductListed.test(product.getProductId())) {
                throw new BusinessRuleException(product.getName() + " is no longer sold. Remove it from your cart.");
            }
            if (!product.isOrderable()) {
                throw new BusinessRuleException(product.getName() + " is now " + product.getStockStatus()
                        + ". All products must be In Stock to place the order.");
            }
            if (quantity > product.getStockQuantity()) {
                throw new BusinessRuleException("Only " + product.getStockQuantity() + " units of "
                        + product.getName() + " are left.");
            }
        }
        // Rule: minimum order value for the categories in the order
        List<OrderItem> items = new ArrayList<>();
        for (Map.Entry<Product, Integer> line : quantities.entrySet()) {
            items.add(new OrderItem(line.getKey(), line.getValue()));
        }
        BillBreakdown bill = billingService.calculate(items);
        BigDecimal minimum = billingService.minimumOrderValueFor(items);
        if (bill.getProductTotal().compareTo(minimum) < 0) {
            throw new BusinessRuleException("Minimum order value for these categories is " + MoneyUtil.format(minimum)
                    + ". Your products total " + MoneyUtil.format(bill.getProductTotal()) + ".");
        }

        // All rules passed: create the order in its initial state
        return new Order(orderIdSupplier.get(), customer, items, LocalDateTime.now(clock),
                deliveryDate, timeSlot, bill, new PlacedState());
    }

    /** Delivery must be from tomorrow up to MAX_DAYS_AHEAD days from today. */
    public static void validateDeliveryDate(LocalDate deliveryDate, Clock clock) {
        if (deliveryDate == null) {
            throw new ValidationException("Please choose a delivery date.");
        }
        LocalDate today = LocalDate.now(clock);
        if (!deliveryDate.isAfter(today)) {
            throw new BusinessRuleException(deliveryDate.equals(today)
                    ? "Same-day delivery is not available. Choose tomorrow or later."
                    : "Delivery date cannot be in the past.");
        }
        if (deliveryDate.isAfter(today.plusDays(MAX_DAYS_AHEAD))) {
            throw new BusinessRuleException("Delivery can be booked at most " + MAX_DAYS_AHEAD + " days ahead.");
        }
    }
}
