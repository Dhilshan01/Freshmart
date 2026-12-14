package com.freshmart;

import com.freshmart.billing.BillingService;
import com.freshmart.repository.CustomerRepository;
import com.freshmart.repository.OrderRepository;
import com.freshmart.repository.ProductRepository;
import com.freshmart.service.AdminAuthService;
import com.freshmart.service.CustomerService;
import com.freshmart.service.InvoiceService;
import com.freshmart.service.OrderService;
import com.freshmart.service.ProductService;
import com.freshmart.ui.AppContext;
import com.freshmart.ui.ConsoleIO;
import com.freshmart.ui.InputClosedException;
import com.freshmart.ui.MainMenu;
import com.freshmart.util.DataSeeder;
import com.freshmart.util.IdGenerator;

import java.time.Clock;

/**
 * Entry point. Builds the object graph by hand (repositories -> services -> menus),
 * loads the sample data and starts the main menu.
 *
 * Demo logins: administrator admin / admin123; customer nimal@example.com / nimal123.
 */
public final class FreshMartApp {

    private FreshMartApp() {
    }

    public static AppContext createApplication(Clock clock) {
        IdGenerator ids = new IdGenerator();
        ProductRepository productRepository = new ProductRepository();
        CustomerRepository customerRepository = new CustomerRepository();
        OrderRepository orderRepository = new OrderRepository();

        ProductService productService = new ProductService(productRepository, orderRepository, ids);
        CustomerService customerService = new CustomerService(customerRepository, ids);
        InvoiceService invoiceService = new InvoiceService(ids, clock);
        OrderService orderService = new OrderService(productRepository, orderRepository,
                BillingService.createDefault(), invoiceService, ids, clock);
        AdminAuthService adminAuthService = new AdminAuthService();

        DataSeeder.seed(productService, customerService, adminAuthService);
        return new AppContext(productService, customerService, orderService, invoiceService, adminAuthService);
    }

    public static void main(String[] args) {
        ConsoleIO io = new ConsoleIO(System.in, System.out);
        AppContext app = createApplication(Clock.systemDefaultZone());
        io.println("Welcome to FreshMart Grocery Delivery.");
        io.println("Demo logins - admin: admin / admin123 | customer: nimal@example.com / nimal123");
        try {
            new MainMenu(io, app).run();
        } catch (InputClosedException e) {
            io.println();
        }
        io.println("Thank you for using FreshMart. Goodbye!");
    }
}
