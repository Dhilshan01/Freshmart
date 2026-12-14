package com.freshmart.service;

import com.freshmart.model.BillBreakdown;
import com.freshmart.model.Customer;
import com.freshmart.model.Invoice;
import com.freshmart.model.Order;
import com.freshmart.model.OrderItem;
import com.freshmart.model.ProductCategory;
import com.freshmart.util.IdGenerator;
import com.freshmart.util.MoneyUtil;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;

/** Issues invoices and renders them as fixed-width text for the console. */
public class InvoiceService {

    private static final int WIDTH = 80;
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("EEE, dd MMM yyyy");

    private final IdGenerator idGenerator;
    private final Clock clock;

    public InvoiceService(IdGenerator idGenerator, Clock clock) {
        this.idGenerator = idGenerator;
        this.clock = clock;
    }

    public Invoice createInvoice(Order order) {
        return new Invoice(idGenerator.next("INV-", 4), order, LocalDateTime.now(clock));
    }

    /**
     * Builds the printable invoice: customer details, every product line
     * (ID, name, category, unit price, quantity), product total, discounts,
     * delivery fee, tax and the final payable amount.
     */
    public String render(Invoice invoice) {
        Order order = invoice.getOrder();
        Customer customer = invoice.getCustomer();
        BillBreakdown bill = invoice.getBill();
        StringBuilder out = new StringBuilder();

        out.append(line('=')).append(centre("FRESHMART GROCERY DELIVERY")).append(centre("INVOICE")).append(line('='));
        out.append(String.format("Invoice No : %-25s Issued   : %s%n", invoice.getInvoiceNumber(),
                invoice.getIssuedAt().format(DATE_TIME)));
        out.append(String.format("Order ID   : %-25s Status   : %s%n", order.getOrderId(), order.getStatus()));
        out.append(String.format("Delivery   : %s, %s%n", order.getDeliveryDate().format(DATE), order.getTimeSlot()));
        out.append(line('-'));

        out.append("CUSTOMER DETAILS\n");
        out.append(String.format("Name       : %s%n", customer.getFullName()));
        out.append(String.format("NIC        : %s%n", customer.getNic()));
        out.append(String.format("Contact    : %s%n", customer.getContactNumber()));
        out.append(String.format("E-mail     : %s%n", customer.getEmail()));
        out.append(String.format("Address    : %s%n", customer.getDeliveryAddress()));
        out.append(line('-'));

        out.append(String.format("%-6s %-22s %-20s %11s %4s %12s%n",
                "ID", "Product", "Category", "Unit Price", "Qty", "Amount"));
        out.append(line('-'));
        for (OrderItem item : order.getItems()) {
            out.append(String.format("%-6s %-22s %-20s %11s %4d %12s%n",
                    item.getProductId(), truncate(item.getProductName(), 22), item.getCategory(),
                    MoneyUtil.plain(item.getUnitPrice()), item.getQuantity(), MoneyUtil.plain(item.getLineTotal())));
        }
        out.append(line('-'));

        out.append(amountRow("Product total", bill.getProductTotal()));
        if (bill.isDiscountApplied()) {
            out.append("Discounts (order value over LKR 10,000):\n");
            for (Map.Entry<ProductCategory, BigDecimal> entry : bill.getCategoryDiscounts().entrySet()) {
                ProductCategory category = entry.getKey();
                out.append(amountRow("   " + category + " " + MoneyUtil.percent(category.getDiscountRate())
                        + " of " + MoneyUtil.plain(bill.getCategorySubtotals().get(category)), entry.getValue().negate()));
            }
            out.append(amountRow("Total discount", bill.getDiscount().negate()));
        } else {
            out.append(amountRow("Discount (order value not over LKR 10,000)", MoneyUtil.ZERO));
        }
        out.append(amountRow("Delivery fee", bill.getDeliveryFee()));
        out.append("Tax:\n");
        for (Map.Entry<ProductCategory, BigDecimal> entry : bill.getCategoryTaxes().entrySet()) {
            ProductCategory category = entry.getKey();
            out.append(amountRow("   " + category + " " + MoneyUtil.percent(category.getTaxRate())
                    + " of " + MoneyUtil.plain(bill.getTaxableAmount(category)), entry.getValue()));
        }
        out.append(amountRow("Total tax", bill.getTax()));
        out.append(line('='));
        out.append(String.format("%-50s %29s%n", "FINAL PAYABLE AMOUNT", MoneyUtil.format(bill.getFinalAmount())));
        out.append(line('='));
        out.append(centre("Thank you for shopping with FreshMart!"));
        return out.toString();
    }

    private static String amountRow(String label, BigDecimal amount) {
        return String.format("%-62s %17s%n", label, MoneyUtil.plain(amount));
    }

    private static String line(char c) {
        return String.valueOf(c).repeat(WIDTH) + "\n";
    }

    private static String centre(String text) {
        int padding = Math.max(0, (WIDTH - text.length()) / 2);
        return " ".repeat(padding) + text + "\n";
    }

    private static String truncate(String text, int max) {
        return text.length() <= max ? text : text.substring(0, max - 1) + ".";
    }
}
