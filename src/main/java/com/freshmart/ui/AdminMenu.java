package com.freshmart.ui;

import com.freshmart.model.Administrator;
import com.freshmart.model.Order;
import com.freshmart.model.OrderStatus;
import com.freshmart.model.Product;
import com.freshmart.model.ProductCategory;
import com.freshmart.model.StockStatus;
import com.freshmart.util.MoneyUtil;
import com.freshmart.util.Validator;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/** Administrator functions: product records, stock, inventory report and order progress. */
public class AdminMenu extends Menu {

    private final AppContext app;
    private final Administrator admin;

    public AdminMenu(ConsoleIO io, AppContext app, Administrator admin) {
        super(io);
        this.app = app;
        this.admin = admin;
    }

    @Override
    protected String getTitle() {
        return "ADMINISTRATOR MENU";
    }

    @Override
    protected void showStatusLine() {
        io.println("  Logged in as " + admin.getFullName() + " (" + admin.getRole() + ")  |  "
                + app.products().getAllProducts().size() + " products, "
                + app.orders().getActiveOrders().size() + " active orders");
    }

    @Override
    protected List<MenuOption> getOptions() {
        return List.of(
                new MenuOption("View inventory by category", this::viewInventory),
                new MenuOption("Add a product", this::addProduct),
                new MenuOption("Update a product", this::updateProduct),
                new MenuOption("Remove a product", this::removeProduct),
                new MenuOption("Update stock quantity", this::updateStockQuantity),
                new MenuOption("Update stock status", this::updateStockStatus),
                new MenuOption("Manage orders (view, advance status, invoices)", this::manageOrders));
    }

    @Override
    protected String getExitLabel() {
        return "Log out";
    }

    /** Inventory report: one table per category, plus a count of items needing attention. */
    private void viewInventory() {
        io.printHeader("INVENTORY BY CATEGORY");
        int attention = 0;
        for (Map.Entry<ProductCategory, List<Product>> group : app.products().getInventoryByCategory().entrySet()) {
            io.println();
            io.println("  == " + group.getKey().getDisplayName().toUpperCase() + " ==");
            TablePrinter.printProducts(io, group.getValue(), true);
            for (Product p : group.getValue()) {
                if (p.getStockStatus() != StockStatus.IN_STOCK) {
                    attention++;
                }
            }
        }
        io.println();
        io.info(attention + " product(s) are Low Stock or Out of Stock.");
    }

    private void addProduct() {
        io.printHeader("ADD PRODUCT");
        String name = io.readValidated("Product name", Validator::productName);
        io.println("  Category:");
        ProductCategory category = io.chooseEnum("Category", ProductCategory.values());
        BigDecimal price = io.readAmount("Unit price (LKR)");
        int quantity = io.readInt("Opening stock quantity", 0, Validator.MAX_STOCK_QUANTITY);
        Product product = app.products().addProduct(name, category, price, quantity);
        io.success("Added " + product.getProductId() + " " + product.getName() + " (" + product.getStockStatus() + ").");
    }

    private void updateProduct() {
        io.printHeader("UPDATE PRODUCT");
        Product product = app.products().getProduct(io.readRequired("Product ID"));
        io.info("Press Enter to keep the value in brackets.");
        String name = io.readOptional("Name", product.getName());
        ProductCategory category = null;
        if (io.confirm("Change category (currently " + product.getCategory() + ")?")) {
            category = io.chooseEnum("Category", ProductCategory.values());
        }
        BigDecimal price = io.readOptionalAmount("Unit price (LKR)", MoneyUtil.plain(product.getUnitPrice()));
        app.products().updateProduct(product.getProductId(), name, category, price);
        io.success("Updated: " + product.getProductId() + " " + product.getName() + ", " + product.getCategory()
                + ", " + MoneyUtil.format(product.getUnitPrice()) + ".");
    }

    private void removeProduct() {
        io.printHeader("REMOVE PRODUCT");
        Product product = app.products().getProduct(io.readRequired("Product ID"));
        if (io.confirm("Remove " + product.getProductId() + " " + product.getName() + " permanently?")) {
            app.products().removeProduct(product.getProductId());
            io.success(product.getName() + " removed.");
        } else {
            io.info("Product kept.");
        }
    }

    private void updateStockQuantity() {
        io.printHeader("UPDATE STOCK QUANTITY");
        Product product = app.products().getProduct(io.readRequired("Product ID"));
        io.println("  " + product.getName() + ": " + product.getStockQuantity() + " units, " + product.getStockStatus());
        int quantity = io.readInt("New stock quantity", 0, Validator.MAX_STOCK_QUANTITY);
        app.products().updateStockQuantity(product.getProductId(), quantity);
        io.success(product.getName() + " now has " + quantity + " units (" + product.getStockStatus() + ").");
    }

    private void updateStockStatus() {
        io.printHeader("UPDATE STOCK STATUS");
        Product product = app.products().getProduct(io.readRequired("Product ID"));
        io.println("  " + product.getName() + ": " + product.getStockQuantity() + " units, " + product.getStockStatus());
        io.info("Status changes automatically with quantity (Low Stock at " + StockStatus.LOW_STOCK_THRESHOLD
                + " or fewer). Use this to override it, e.g. to withdraw a batch.");
        StockStatus status = io.chooseEnum("New status", StockStatus.values());
        app.products().updateStockStatus(product.getProductId(), status);
        io.success(product.getName() + " is now " + product.getStockStatus() + ".");
    }

    private void manageOrders() {
        io.printHeader("MANAGE ORDERS");
        List<String> activity = app.orders().getActivityLog().getRecentEntries();
        if (!activity.isEmpty()) {
            io.println("  Recent order activity (newest first):");
            for (int i = 0; i < Math.min(5, activity.size()); i++) {
                io.println("    " + activity.get(i));
            }
            io.println();
        }
        List<Order> orders = app.orders().getAllOrders();
        TablePrinter.printOrders(io, orders, true);
        if (orders.isEmpty()) {
            return;
        }
        io.println("  [1] Advance an order to its next status   [2] View an invoice   [0] Back");
        int choice = io.readInt("Choose", 0, 2);
        if (choice == 0) {
            return;
        }
        Order order = app.orders().findOrder(io.readRequired("Order ID"));
        if (choice == 1) {
            OrderStatus next = order.getNextStatus();
            if (next == null) {
                io.error("Order " + order.getOrderId() + " is already " + order.getStatus() + ".");
            } else if (io.confirm("Move " + order.getOrderId() + " from " + order.getStatus() + " to " + next + "?")) {
                app.orders().advanceOrderStatus(order.getOrderId());
                io.success(order.getOrderId() + " is now " + order.getStatus() + ".");
            }
        } else {
            io.println(app.invoices().render(order.getInvoice()));
        }
    }
}
