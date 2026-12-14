package com.freshmart.observer;

import com.freshmart.model.Order;
import com.freshmart.model.OrderStatus;

/**
 * Observer pattern: anything that wants to hear about order status changes implements this.
 * An Order keeps a list of observers and calls them every time its status changes,
 * so the order does not need to know who is listening or what they do with the news.
 */
public interface OrderObserver {

    /**
     * @param order     the order that changed
     * @param oldStatus the previous status, or null when the order has just been placed
     * @param newStatus the status the order now has
     */
    void onStatusChanged(Order order, OrderStatus oldStatus, OrderStatus newStatus);
}
