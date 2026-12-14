package com.freshmart.service;

import com.freshmart.billing.BillingService;
import com.freshmart.exception.BusinessRuleException;
import com.freshmart.exception.NotFoundException;
import com.freshmart.exception.ValidationException;
import com.freshmart.model.BillBreakdown;
import com.freshmart.model.CartItem;
import com.freshmart.model.Customer;
import com.freshmart.model.DeliveryTimeSlot;
import com.freshmart.model.Order;
import com.freshmart.model.OrderBuilder;
import com.freshmart.model.OrderItem;
import com.freshmart.model.Product;
import com.freshmart.model.ShoppingCart;
import com.freshmart.observer.OrderActivityLog;
import com.freshmart.repository.OrderRepository;
import com.freshmart.repository.ProductRepository;
import com.freshmart.util.IdGenerator;
import com.freshmart.util.MoneyUtil;
import com.freshmart.util.Validator;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Cart, checkout, cancellation and order-progress logic. Orders are built with the
 * OrderBuilder (Builder pattern), move through their life-cycle by their State objects
 * (State pattern) and notify their observers (Observer pattern) on every change.
 * A {@link Clock} is injected so "today" can be fixed in tests (same-day rule).
 */
public class OrderService {

    /** Customers may book delivery at most this many days ahead (assumption). */
    public static final int MAX_DAYS_AHEAD = OrderBuilder.MAX_DAYS_AHEAD;

    private final ProductRepository productRepository;
    private final OrderRepository orderRepository;
    private final BillingService billingService;
    private final InvoiceService invoiceService;
    private final IdGenerator idGenerator;
    private final Clock clock;
    /** Observer that records recent status changes for administrators. */
    private final OrderActivityLog activityLog;

    public OrderService(ProductRepository productRepository, OrderRepository orderRepository,
                        BillingService billingService, InvoiceService invoiceService,
                        IdGenerator idGenerator, Clock clock) {
        this.productRepository = productRepository;
        this.orderRepository = orderRepository;
        this.billingService = billingService;
        this.invoiceService = invoiceService;
        this.idGenerator = idGenerator;
        this.clock = clock;
        this.activityLog = new OrderActivityLog(clock);
    }

    // ------------------------------------------------------------------ cart

    /**
     * Adds a product to the cart. Rejected early if the product is not In Stock or
     * if the cart would hold more units than are available.
     */
    public void addToCart(ShoppingCart cart, String productId, int quantity) {
        Product product = findProduct(productId);
        Validator.orderQuantity(quantity);
        if (!product.isOrderable()) {
            throw new BusinessRuleException(product.getName() + " is " + product.getStockStatus()
                    + " and cannot be ordered right now.");
        }
        int newQuantity = cart.quantityOf(product.getProductId()) + quantity;
        Validator.orderQuantity(newQuantity);
        if (newQuantity > product.getStockQuantity()) {
            throw new BusinessRuleException("Only " + product.getStockQuantity() + " units of "
                    + product.getName() + " are available.");
        }
        cart.addItem(product, quantity);
    }

    /** Changes the quantity of a cart line, with the same stock check as adding. */
    public void updateCartQuantity(ShoppingCart cart, String productId, int quantity) {
        CartItem item = cart.getItem(productId);
        if (item == null) {
            throw new NotFoundException("That product is not in your cart.");
        }
        Validator.orderQuantity(quantity);
        if (quantity > item.getProduct().getStockQuantity()) {
            throw new BusinessRuleException("Only " + item.getProduct().getStockQuantity() + " units are available.");
        }
        cart.updateQuantity(productId, quantity);
    }

    /** Bill the customer would pay for the current cart (shown before confirming). */
    public BillBreakdown previewBill(ShoppingCart cart) {
        return billingService.calculate(toOrderItems(cart));
    }

    public BigDecimal minimumOrderValueFor(ShoppingCart cart) {
        return billingService.minimumOrderValueFor(toOrderItems(cart));
    }

    // ------------------------------------------------------------------ checkout

    /**
     * Places an order. The OrderBuilder checks every order rule before the order exists,
     * so a failed checkout never leaves stock half-deducted. Once built, the order is
     * saved, stock is reduced, the invoice is issued and the observers are attached
     * and told that the order has been placed.
     */
    public Order placeOrder(Customer customer, ShoppingCart cart, LocalDate deliveryDate, DeliveryTimeSlot timeSlot) {
        Order order = new OrderBuilder(billingService, clock, productRepository::existsById)
                .forCustomer(customer)
                .fromCart(cart)
                .deliveryDate(deliveryDate)
                .timeSlot(timeSlot)
                .build(() -> idGenerator.next("ORD-", 4));

        for (OrderItem item : order.getItems()) {
            item.getProduct().reduceStock(item.getQuantity());
        }
        order.setInvoice(invoiceService.createInvoice(order));
        orderRepository.save(order);
        customer.addOrder(order);
        cart.clear();

        // Observer pattern: the customer and the admin activity log follow every status change
        order.attach(customer);
        order.attach(activityLog);
        order.announcePlaced();
        return order;
    }

    /** Delivery must be from tomorrow up to MAX_DAYS_AHEAD days from today. */
    public void validateDeliveryDate(LocalDate deliveryDate) {
        OrderBuilder.validateDeliveryDate(deliveryDate, clock);
    }

    /** Dates a customer can pick from: tomorrow to MAX_DAYS_AHEAD days ahead. */
    public List<LocalDate> getAvailableDeliveryDates() {
        List<LocalDate> dates = new ArrayList<>();
        LocalDate today = LocalDate.now(clock);
        for (int day = 1; day <= MAX_DAYS_AHEAD; day++) {
            dates.add(today.plusDays(day));
        }
        return dates;
    }

    // ------------------------------------------------------------------ after the order

    /**
     * Cancels a customer's own order if it is still Placed or Packed,
     * and returns the units to stock.
     */
    public Order cancelOrder(Customer customer, String orderId) {
        Order order = findOrder(orderId);
        if (!order.getCustomer().getNic().equals(customer.getNic())) {
            throw new NotFoundException("No order " + orderId + " was found in your history.");
        }
        if (!order.cancel()) {
            throw new BusinessRuleException("Order " + order.getOrderId() + " is " + order.getStatus()
                    + " and can no longer be cancelled.");
        }
        for (OrderItem item : order.getItems()) {
            item.getProduct().restoreStock(item.getQuantity());
        }
        return order;
    }

    /** Administrator moves an order to its next stage (Placed -> Packed -> Out for Delivery -> Delivered). */
    public Order advanceOrderStatus(String orderId) {
        Order order = findOrder(orderId);
        if (!order.advanceStatus()) {
            throw new BusinessRuleException("Order " + order.getOrderId() + " is already " + order.getStatus() + ".");
        }
        return order;
    }

    public Order findOrder(String orderId) {
        return orderRepository.findById(orderId)
                .orElseThrow(() -> new NotFoundException("No order found with ID " + orderId + "."));
    }

    public List<Order> getAllOrders() {
        return orderRepository.findAll();
    }

    public OrderActivityLog getActivityLog() {
        return activityLog;
    }

    public List<Order> getActiveOrders() {
        return orderRepository.findActive();
    }

    // ------------------------------------------------------------------ helpers

    private Product findProduct(String productId) {
        return productRepository.findById(productId)
                .orElseThrow(() -> new NotFoundException("No product found with ID " + productId + "."));
    }

    /** Snapshots each cart line into an OrderItem (freezes name, category and price). */
    private List<OrderItem> toOrderItems(ShoppingCart cart) {
        List<OrderItem> items = new ArrayList<>();
        for (CartItem cartItem : cart.getItems()) {
            items.add(new OrderItem(cartItem.getProduct(), cartItem.getQuantity()));
        }
        return items;
    }
}
