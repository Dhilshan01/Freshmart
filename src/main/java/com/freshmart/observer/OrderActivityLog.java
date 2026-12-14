package com.freshmart.observer;

import com.freshmart.model.Order;
import com.freshmart.model.OrderStatus;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/**
 * A second observer, used by administrators: keeps the most recent order status changes
 * across all customers. An ArrayDeque is used so the newest entry is added at the front
 * and the oldest is dropped from the back in O(1) once the log is full.
 */
public class OrderActivityLog implements OrderObserver {

    private static final int CAPACITY = 20;
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("dd MMM HH:mm");

    private final Deque<String> entries = new ArrayDeque<>();
    private final Clock clock;

    public OrderActivityLog(Clock clock) {
        this.clock = clock;
    }

    @Override
    public void onStatusChanged(Order order, OrderStatus oldStatus, OrderStatus newStatus) {
        String change = oldStatus == null ? "placed" : oldStatus + " -> " + newStatus;
        entries.addFirst(LocalDateTime.now(clock).format(TIME) + "  " + order.getOrderId() + "  "
                + order.getCustomer().getFullName() + "  " + change);
        if (entries.size() > CAPACITY) {
            entries.removeLast();
        }
    }

    /** Newest first. */
    public List<String> getRecentEntries() {
        return new ArrayList<>(entries);
    }
}
