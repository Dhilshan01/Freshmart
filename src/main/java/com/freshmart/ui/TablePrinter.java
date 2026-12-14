package com.freshmart.ui;

import com.freshmart.model.BillBreakdown;
import com.freshmart.model.CartItem;
import com.freshmart.model.Order;
import com.freshmart.model.Product;
import com.freshmart.model.ProductCategory;
import com.freshmart.model.ShoppingCart;
import com.freshmart.util.MoneyUtil;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

/** Fixed-width tables shared by the customer and administrator menus. */
public final class TablePrinter {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd MMM yyyy");

    private TablePrinter() {
    }

    /** Product list. Administrators also see the exact stock quantity. */
    public static void printProducts(ConsoleIO io, List<Product> products, boolean showQuantity) {
        if (products.isEmpty()) {
            io.info("No products to show.");
            return;
        }
        String header = showQuantity
                ? String.format("  %-6s %-24s %-20s %12s %6s  %-12s", "ID", "Name", "Category", "Unit Price", "Qty", "Status")
                : String.format("  %-6s %-24s %-20s %12s  %-12s", "ID", "Name", "Category", "Unit Price", "Status");
        io.println(header);
        io.printDivider();
        for (Product p : products) {
            io.println(showQuantity
                    ? String.format("  %-6s %-24s %-20s %12s %6d  %-12s", p.getProductId(), cut(p.getName(), 24),
                    p.getCategory(), MoneyUtil.plain(p.getUnitPrice()), p.getStockQuantity(), p.getStockStatus())
                    : String.format("  %-6s %-24s %-20s %12s  %-12s", p.getProductId(), cut(p.getName(), 24),
                    p.getCategory(), MoneyUtil.plain(p.getUnitPrice()), p.getStockStatus()));
        }
        io.println("  " + products.size() + " product(s). Prices in LKR.");
    }

    public static void printCart(ConsoleIO io, ShoppingCart cart) {
        if (cart.isEmpty()) {
            io.info("Your cart is empty.");
            return;
        }
        io.println(String.format("  %-6s %-24s %-20s %11s %4s %12s", "ID", "Product", "Category", "Unit Price", "Qty", "Amount"));
        io.printDivider();
        for (CartItem item : cart.getItems()) {
            Product p = item.getProduct();
            io.println(String.format("  %-6s %-24s %-20s %11s %4d %12s", p.getProductId(), cut(p.getName(), 24),
                    p.getCategory(), MoneyUtil.plain(p.getUnitPrice()), item.getQuantity(),
                    MoneyUtil.plain(item.getLineTotal())));
        }
        io.printDivider();
        io.println(String.format("  %-68s %10s", "Cart subtotal (LKR)", MoneyUtil.plain(cart.getSubtotal())));
    }

    public static void printOrders(ConsoleIO io, List<Order> orders, boolean showCustomer) {
        if (orders.isEmpty()) {
            io.info("No orders to show.");
            return;
        }
        io.println(showCustomer
                ? String.format("  %-9s %-18s %-12s %-10s %-17s %13s", "Order", "Customer", "Delivery", "Slot", "Status", "Total (LKR)")
                : String.format("  %-9s %-12s %-12s %-10s %5s %-17s %13s", "Order", "Placed", "Delivery", "Slot", "Items", "Status", "Total (LKR)"));
        io.printDivider();
        for (Order o : orders) {
            io.println(showCustomer
                    ? String.format("  %-9s %-18s %-12s %-10s %-17s %13s", o.getOrderId(),
                    cut(o.getCustomer().getFullName(), 18), o.getDeliveryDate().format(DATE),
                    o.getTimeSlot().getLabel(), o.getStatus(), MoneyUtil.plain(o.getBill().getFinalAmount()))
                    : String.format("  %-9s %-12s %-12s %-10s %5d %-17s %13s", o.getOrderId(),
                    o.getPlacedAt().format(DATE), o.getDeliveryDate().format(DATE), o.getTimeSlot().getLabel(),
                    o.getTotalQuantity(), o.getStatus(), MoneyUtil.plain(o.getBill().getFinalAmount())));
        }
    }

    /** Short bill shown at checkout before the customer confirms. */
    public static void printBillSummary(ConsoleIO io, BillBreakdown bill) {
        io.println(row("Product total", MoneyUtil.plain(bill.getProductTotal())));
        io.println(row(bill.isDiscountApplied() ? "Discount (order over LKR 10,000)" : "Discount (not eligible)",
                bill.isDiscountApplied() ? "-" + MoneyUtil.plain(bill.getDiscount()) : "0.00"));
        io.println(row("Delivery fee", MoneyUtil.plain(bill.getDeliveryFee())));
        for (Map.Entry<ProductCategory, java.math.BigDecimal> tax : bill.getCategoryTaxes().entrySet()) {
            io.println(row("Tax - " + tax.getKey() + " " + MoneyUtil.percent(tax.getKey().getTaxRate()),
                    MoneyUtil.plain(tax.getValue())));
        }
        io.printDivider();
        io.println(row("FINAL PAYABLE AMOUNT", MoneyUtil.format(bill.getFinalAmount())));
    }

    private static String row(String label, String value) {
        return String.format("  %-56s %20s", label, value);
    }

    static String cut(String text, int max) {
        return text.length() <= max ? text : text.substring(0, max - 1) + ".";
    }

    static String date(java.time.LocalDate date) {
        return date.format(DATE);
    }
}
