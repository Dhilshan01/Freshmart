package com.freshmart.model;

import com.freshmart.observer.OrderObserver;
import com.freshmart.state.CancelledState;
import com.freshmart.state.OrderState;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * A delivery order placed by a customer.
 *
 * <ul>
 *   <li>Composition: the order owns its OrderItems and its bill.</li>
 *   <li>State pattern: the current stage is an {@link OrderState} object, which decides
 *       what the next stage is and whether the order may be cancelled.</li>
 *   <li>Observer pattern: observers (the customer, the activity log) are told about every
 *       status change, including the moment the order is placed.</li>
 *   <li>Builder pattern: the constructor is package-private, so orders can only be created
 *       through {@link OrderBuilder}, which checks every order rule first.</li>
 * </ul>
 */
public class Order {

    private final String orderId;
    private final Customer customer;
    private final List<OrderItem> items;
    private final LocalDateTime placedAt;
    private final LocalDate deliveryDate;
    private final DeliveryTimeSlot timeSlot;
    private final BillBreakdown bill;
    private final List<OrderObserver> observers = new ArrayList<>();
    private OrderState state;
    private Invoice invoice;

    Order(String orderId, Customer customer, List<OrderItem> items, LocalDateTime placedAt,
          LocalDate deliveryDate, DeliveryTimeSlot timeSlot, BillBreakdown bill, OrderState initialState) {
        this.orderId = orderId;
        this.customer = customer;
        this.items = new ArrayList<>(items);
        this.placedAt = placedAt;
        this.deliveryDate = deliveryDate;
        this.timeSlot = timeSlot;
        this.bill = bill;
        this.state = initialState;
    }

    // ------------------------------------------------------------------ State pattern

    /** Moves the order to the next stage chosen by its current state. Returns false if there is none. */
    public boolean advanceStatus() {
        OrderState next = state.nextState();
        if (next == null) {
            return false;
        }
        changeState(next);
        return true;
    }

    /** Cancels the order if its current state allows it (Placed or Packed). Returns false otherwise. */
    public boolean cancel() {
        if (!state.canCancel()) {
            return false;
        }
        changeState(new CancelledState());
        return true;
    }

    /** True while the order may still be cancelled. */
    public boolean canCancel() {
        return state.canCancel();
    }

    /** The status the order would move to next, or null if it is finished. */
    public OrderStatus getNextStatus() {
        OrderState next = state.nextState();
        return next == null ? null : next.getStatus();
    }

    private void changeState(OrderState newState) {
        OrderStatus oldStatus = state.getStatus();
        state = newState;
        notifyObservers(oldStatus, newState.getStatus());
    }

    // ------------------------------------------------------------------ Observer pattern

    public void attach(OrderObserver observer) {
        if (!observers.contains(observer)) {
            observers.add(observer);
        }
    }

    public void detach(OrderObserver observer) {
        observers.remove(observer);
    }

    /** Called once by OrderService after the order has been saved, to announce that it was placed. */
    public void announcePlaced() {
        notifyObservers(null, state.getStatus());
    }

    private void notifyObservers(OrderStatus oldStatus, OrderStatus newStatus) {
        for (OrderObserver observer : new ArrayList<>(observers)) {
            observer.onStatusChanged(this, oldStatus, newStatus);
        }
    }

    // ------------------------------------------------------------------ data

    public int getTotalQuantity() {
        int total = 0;
        for (OrderItem item : items) {
            total += item.getQuantity();
        }
        return total;
    }

    public String getOrderId() { return orderId; }
    public Customer getCustomer() { return customer; }
    public List<OrderItem> getItems() { return Collections.unmodifiableList(items); }
    public LocalDateTime getPlacedAt() { return placedAt; }
    public LocalDate getDeliveryDate() { return deliveryDate; }
    public DeliveryTimeSlot getTimeSlot() { return timeSlot; }
    public BillBreakdown getBill() { return bill; }
    public OrderStatus getStatus() { return state.getStatus(); }
    public OrderState getState() { return state; }
    public Invoice getInvoice() { return invoice; }
    public void setInvoice(Invoice invoice) { this.invoice = invoice; }
}
