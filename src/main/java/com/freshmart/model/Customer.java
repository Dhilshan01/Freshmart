package com.freshmart.model;

import com.freshmart.observer.OrderObserver;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * A registered FreshMart customer. Besides the common user details a customer
 * has a NIC (unique, never changed after registration), a delivery address
 * and an order history kept in the order the orders were placed.
 *
 * Observer pattern: a customer observes each of their own orders and receives a
 * notification in their inbox every time the order's status changes.
 */
public class Customer extends User implements OrderObserver {

    private final String nic;
    private String deliveryAddress;
    /** Orders in placement order; an ArrayList gives cheap appends and indexed display. */
    private final List<Order> orderHistory = new ArrayList<>();
    /** Notifications newest last; unreadCount says how many have not been viewed yet. */
    private final List<String> notifications = new ArrayList<>();
    private int unreadCount;

    public Customer(String userId, String nic, String fullName, String contactNumber,
                    String deliveryAddress, String email, String password) {
        super(userId, fullName, email, contactNumber, password);
        this.nic = nic;
        this.deliveryAddress = deliveryAddress;
    }

    @Override
    public String getRole() {
        return "Customer";
    }

    /** Receives an order status change (Observer pattern) and stores it as a notification. */
    @Override
    public void onStatusChanged(Order order, OrderStatus oldStatus, OrderStatus newStatus) {
        String message = oldStatus == null
                ? "Order " + order.getOrderId() + " has been placed for delivery on " + order.getDeliveryDate() + "."
                : "Order " + order.getOrderId() + " changed from " + oldStatus + " to " + newStatus + ".";
        notifications.add(message);
        unreadCount++;
    }

    /** All notifications, oldest first. */
    public List<String> getNotifications() {
        return Collections.unmodifiableList(notifications);
    }

    public int getUnreadCount() {
        return unreadCount;
    }

    public void markNotificationsRead() {
        unreadCount = 0;
    }

    /** Called by OrderService once an order has been accepted. */
    public void addOrder(Order order) {
        orderHistory.add(order);
    }

    /** Read-only view so callers cannot add or remove orders behind the service's back. */
    public List<Order> getOrderHistory() {
        return Collections.unmodifiableList(orderHistory);
    }

    /** True if the customer has an order that is still being processed or delivered. */
    public boolean hasActiveOrders() {
        for (Order order : orderHistory) {
            if (!order.getStatus().isFinal()) {
                return true;
            }
        }
        return false;
    }

    public String getNic() { return nic; }
    public String getDeliveryAddress() { return deliveryAddress; }
    public void setDeliveryAddress(String deliveryAddress) { this.deliveryAddress = deliveryAddress; }
}
