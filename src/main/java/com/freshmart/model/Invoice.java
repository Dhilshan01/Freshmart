package com.freshmart.model;

import java.time.LocalDateTime;

/** The invoice issued for an order. Its figures come from the order's BillBreakdown. */
public class Invoice {

    private final String invoiceNumber;
    private final Order order;
    private final LocalDateTime issuedAt;

    public Invoice(String invoiceNumber, Order order, LocalDateTime issuedAt) {
        this.invoiceNumber = invoiceNumber;
        this.order = order;
        this.issuedAt = issuedAt;
    }

    public String getInvoiceNumber() { return invoiceNumber; }
    public Order getOrder() { return order; }
    public Customer getCustomer() { return order.getCustomer(); }
    public BillBreakdown getBill() { return order.getBill(); }
    public LocalDateTime getIssuedAt() { return issuedAt; }
}
