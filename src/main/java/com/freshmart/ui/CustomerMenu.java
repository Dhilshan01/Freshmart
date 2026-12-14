package com.freshmart.ui;

import com.freshmart.exception.FreshMartException;
import com.freshmart.exception.NotFoundException;
import com.freshmart.model.BillBreakdown;
import com.freshmart.model.Customer;
import com.freshmart.model.DeliveryTimeSlot;
import com.freshmart.model.Order;
import com.freshmart.model.Product;
import com.freshmart.model.ProductCategory;
import com.freshmart.model.ShoppingCart;
import com.freshmart.service.ProductSortOrder;
import com.freshmart.util.MoneyUtil;
import com.freshmart.util.Validator;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/** Everything a logged-in customer can do. The shopping cart lives for the length of the session. */
public class CustomerMenu extends Menu {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("EEE, dd MMM yyyy");

    private final AppContext app;
    private final Customer customer;
    private final ShoppingCart cart = new ShoppingCart();

    public CustomerMenu(ConsoleIO io, AppContext app, Customer customer) {
        super(io);
        this.app = app;
        this.customer = customer;
    }

    @Override
    protected String getTitle() {
        return "CUSTOMER MENU";
    }

    @Override
    protected void showStatusLine() {
        io.println("  Logged in as " + customer.getFullName() + "  |  Cart: " + cart.size() + " item(s), "
                + MoneyUtil.format(cart.getSubtotal()) + "  |  New notifications: " + customer.getUnreadCount());
    }

    @Override
    protected List<MenuOption> getOptions() {
        return List.of(
                new MenuOption("Browse products by category", this::browse),
                new MenuOption("Search products by name or ID", this::search),
                new MenuOption("View / edit cart (" + cart.size() + ")", this::manageCart),
                new MenuOption("Checkout and place order", this::checkout),
                new MenuOption("Order history and invoices", this::orderHistory),
                new MenuOption("Cancel an order", this::cancelOrder),
                new MenuOption("Notifications (" + customer.getUnreadCount() + " new)", this::showNotifications),
                new MenuOption("My account", this::manageAccount));
    }

    @Override
    protected String getExitLabel() {
        return "Log out";
    }

    /** Warn before logging out with items still in the cart (they would be lost). */
    @Override
    protected boolean confirmExit() {
        return cart.isEmpty() || io.confirm("Your cart has " + cart.size() + " item(s) that will be lost. Log out?");
    }

    // ------------------------------------------------------------------ browsing and searching

    private void browse() {
        io.printHeader("BROWSE PRODUCTS");
        ProductCategory category = io.chooseEnum("Category", ProductCategory.values());
        io.println("  Sort by:");
        ProductSortOrder sort = io.chooseEnum("Sort order", ProductSortOrder.values());
        List<Product> products = app.products().browseByCategory(category, sort);
        io.println("  " + category + ": delivery fee " + MoneyUtil.format(category.getDeliveryFee())
                + ", minimum order " + MoneyUtil.format(category.getMinimumOrderValue()));
        TablePrinter.printProducts(io, products, false);
        offerAddToCart(products);
    }

    private void search() {
        io.printHeader("SEARCH PRODUCTS");
        String query = io.readRequired("Product name or ID");
        List<Product> results = app.products().search(query);
        if (results.isEmpty()) {
            io.info("No products match '" + query + "'. Try part of the name, e.g. 'milk'.");
            return;
        }
        TablePrinter.printProducts(io, results, false);
        offerAddToCart(results);
    }

    /** After a product list, lets the customer add items until they press Enter. */
    private void offerAddToCart(List<Product> shown) {
        if (shown.isEmpty()) {
            return;
        }
        while (true) {
            String id = io.readLine("Product ID to add to cart (Enter to go back)");
            if (id.isEmpty()) {
                return;
            }
            try {
                int quantity = io.readInt("Quantity", 1, Validator.MAX_ORDER_QUANTITY);
                app.orders().addToCart(cart, id, quantity);
                Product product = app.products().getProduct(id);
                io.success(quantity + " x " + product.getName() + " added. Cart subtotal: "
                        + MoneyUtil.format(cart.getSubtotal()));
            } catch (FreshMartException e) {
                io.error(e.getMessage());
            }
        }
    }

    // ------------------------------------------------------------------ cart

    private void manageCart() {
        while (true) {
            io.printHeader("YOUR CART");
            TablePrinter.printCart(io, cart);
            if (cart.isEmpty()) {
                return;
            }
            io.println("  [1] Change a quantity   [2] Remove an item   [3] Empty cart   [0] Back");
            int choice = io.readInt("Choose", 0, 3);
            try {
                if (choice == 0) {
                    return;
                } else if (choice == 1) {
                    String id = io.readRequired("Product ID");
                    int quantity = io.readInt("New quantity", 1, Validator.MAX_ORDER_QUANTITY);
                    app.orders().updateCartQuantity(cart, id, quantity);
                    io.success("Quantity updated.");
                } else if (choice == 2) {
                    String id = io.readRequired("Product ID to remove");
                    if (cart.removeItem(id.toUpperCase())) {
                        io.success("Item removed.");
                    } else {
                        io.error("That product is not in your cart.");
                    }
                } else if (io.confirm("Remove all items from your cart?")) {
                    cart.clear();
                    io.success("Cart emptied.");
                }
            } catch (FreshMartException e) {
                io.error(e.getMessage());
            }
        }
    }

    // ------------------------------------------------------------------ checkout

    /**
     * Checkout: show the cart and bill, check the minimum order value early,
     * pick a date and time slot, confirm, then place the order and print the invoice.
     */
    private void checkout() {
        io.printHeader("CHECKOUT");
        if (cart.isEmpty()) {
            io.error("Your cart is empty. Add at least one product first.");
            return;
        }
        TablePrinter.printCart(io, cart);

        BigDecimal minimum = app.orders().minimumOrderValueFor(cart);
        if (cart.getSubtotal().compareTo(minimum) < 0) {
            io.error("Minimum order value for these categories is " + MoneyUtil.format(minimum)
                    + ". Add " + MoneyUtil.format(minimum.subtract(cart.getSubtotal())) + " more to check out.");
            return;
        }

        io.println();
        io.println("  Choose a delivery date (same-day delivery is not available):");
        List<LocalDate> dates = new ArrayList<>(app.orders().getAvailableDeliveryDates());
        for (int i = 0; i < dates.size(); i++) {
            io.println(String.format("    %2d. %s", i + 1, dates.get(i).format(DAY)));
        }
        LocalDate date = dates.get(io.readInt("Delivery date", 1, dates.size()) - 1);
        io.println("  Choose a delivery time slot:");
        DeliveryTimeSlot slot = io.chooseEnum("Time slot", DeliveryTimeSlot.values());

        io.println();
        io.println("  Delivering to: " + customer.getDeliveryAddress());
        io.println("  On: " + date.format(DAY) + ", " + slot);
        io.printDivider();
        BillBreakdown preview = app.orders().previewBill(cart);
        TablePrinter.printBillSummary(io, preview);
        if (!io.confirm("Place this order?")) {
            io.info("Order not placed. Your cart is unchanged.");
            return;
        }
        Order order = app.orders().placeOrder(customer, cart, date, slot);
        io.success("Order " + order.getOrderId() + " placed. Your invoice:");
        io.println();
        io.println(app.invoices().render(order.getInvoice()));
    }

    // ------------------------------------------------------------------ orders

    private void orderHistory() {
        io.printHeader("ORDER HISTORY");
        List<Order> orders = customer.getOrderHistory();
        TablePrinter.printOrders(io, orders, false);
        if (orders.isEmpty()) {
            return;
        }
        String id = io.readLine("Order ID to view its invoice (Enter to go back)");
        if (id.isEmpty()) {
            return;
        }
        Order order = findOwnOrder(id);
        io.println(app.invoices().render(order.getInvoice()));
    }

    private void cancelOrder() {
        io.printHeader("CANCEL AN ORDER");
        List<Order> cancellable = new ArrayList<>();
        for (Order order : customer.getOrderHistory()) {
            if (order.canCancel()) {
                cancellable.add(order);
            }
        }
        if (cancellable.isEmpty()) {
            io.info("You have no orders that can be cancelled. Orders cannot be cancelled once Out for Delivery.");
            return;
        }
        TablePrinter.printOrders(io, cancellable, false);
        String id = io.readRequired("Order ID to cancel");
        Order order = findOwnOrder(id);
        if (io.confirm("Cancel order " + order.getOrderId() + " (" + MoneyUtil.format(order.getBill().getFinalAmount()) + ")?")) {
            app.orders().cancelOrder(customer, order.getOrderId());
            io.success("Order " + order.getOrderId() + " cancelled. Items returned to stock.");
        } else {
            io.info("Order kept.");
        }
    }

    private Order findOwnOrder(String id) {
        for (Order order : customer.getOrderHistory()) {
            if (order.getOrderId().equalsIgnoreCase(id.trim())) {
                return order;
            }
        }
        throw new NotFoundException("No order " + id + " in your history.");
    }

    // ------------------------------------------------------------------ notifications

    /** Shows the order updates the customer has received as an order observer. */
    private void showNotifications() {
        io.printHeader("NOTIFICATIONS");
        List<String> notes = customer.getNotifications();
        if (notes.isEmpty()) {
            io.info("You have no notifications yet.");
            return;
        }
        int firstUnread = notes.size() - customer.getUnreadCount();
        for (int i = notes.size() - 1; i >= 0; i--) {
            io.println((i >= firstUnread ? "  [NEW] " : "        ") + notes.get(i));
        }
        customer.markNotificationsRead();
    }

    // ------------------------------------------------------------------ account

    private void manageAccount() {
        io.printHeader("MY ACCOUNT");
        io.println("  Customer ID : " + customer.getUserId());
        io.println("  NIC         : " + customer.getNic());
        io.println("  Name        : " + customer.getFullName());
        io.println("  Contact     : " + customer.getContactNumber());
        io.println("  Address     : " + customer.getDeliveryAddress());
        io.println("  E-mail      : " + customer.getEmail());
        io.println("  Orders      : " + customer.getOrderHistory().size());
        io.println();
        io.println("  [1] Update details   [2] Change password   [3] Close account   [0] Back");
        int choice = io.readInt("Choose", 0, 3);
        if (choice == 1) {
            io.info("Press Enter to keep the value in brackets. NIC cannot be changed.");
            String name = io.readOptional("Full name", customer.getFullName());
            String phone = io.readOptional("Contact number", customer.getContactNumber());
            String address = io.readOptional("Delivery address", customer.getDeliveryAddress());
            String email = io.readOptional("E-mail", customer.getEmail());
            app.customers().updateProfile(customer, name, phone, address, email);
            io.success("Details updated.");
        } else if (choice == 2) {
            String current = io.readRequired("Current password");
            String next = io.readRequired("New password (min " + Validator.MIN_PASSWORD_LENGTH + " characters)");
            app.customers().changePassword(customer, current, next);
            io.success("Password changed.");
        } else if (choice == 3) {
            if (io.confirm("Close your account permanently?")) {
                app.customers().deleteAccount(customer);
                io.success("Account closed. You have been logged out.");
                cart.clear();
                requestExit();
            }
        }
    }
}
