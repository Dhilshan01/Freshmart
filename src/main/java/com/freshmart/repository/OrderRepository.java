package com.freshmart.repository;

import com.freshmart.model.Order;
import com.freshmart.model.OrderStatus;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Stores orders in a LinkedHashMap keyed by order ID: O(1) look-up while
 * still listing orders in the order they were placed.
 */
public class OrderRepository extends InMemoryRepository<Order> {

    @Override
    protected Map<String, Order> createStore() {
        return new LinkedHashMap<>();
    }

    @Override
    protected String getId(Order order) {
        return order.getOrderId();
    }

    /** Orders that are not yet Delivered or Cancelled. */
    public List<Order> findActive() {
        List<Order> result = new ArrayList<>();
        for (Order order : store.values()) {
            if (!order.getStatus().isFinal()) {
                result.add(order);
            }
        }
        return result;
    }

    public List<Order> findByStatus(OrderStatus status) {
        List<Order> result = new ArrayList<>();
        for (Order order : store.values()) {
            if (order.getStatus() == status) {
                result.add(order);
            }
        }
        return result;
    }
}
