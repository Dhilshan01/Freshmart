package com.freshmart;

import com.freshmart.billing.BillingService;
import com.freshmart.model.Customer;
import com.freshmart.model.Product;
import com.freshmart.model.ProductCategory;
import com.freshmart.model.ShoppingCart;
import com.freshmart.repository.CustomerRepository;
import com.freshmart.repository.OrderRepository;
import com.freshmart.repository.ProductRepository;
import com.freshmart.service.CustomerService;
import com.freshmart.service.InvoiceService;
import com.freshmart.service.OrderService;
import com.freshmart.service.ProductService;
import com.freshmart.util.IdGenerator;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;

/**
 * Builds a fresh, isolated set of services for each test. "Today" is fixed at
 * 1 Dec 2026 10:00 (Asia/Colombo) so date rules give the same result on any day.
 */
public class TestFixture {

    public static final ZoneId ZONE = ZoneId.of("Asia/Colombo");
    public static final LocalDate TODAY = LocalDate.of(2026, 12, 1);

    public final Clock clock = Clock.fixed(LocalDateTime.of(TODAY, java.time.LocalTime.of(10, 0))
            .atZone(ZONE).toInstant(), ZONE);
    public final IdGenerator ids = new IdGenerator();
    public final ProductRepository productRepository = new ProductRepository();
    public final CustomerRepository customerRepository = new CustomerRepository();
    public final OrderRepository orderRepository = new OrderRepository();
    public final ProductService productService = new ProductService(productRepository, orderRepository, ids);
    public final CustomerService customerService = new CustomerService(customerRepository, ids);
    public final InvoiceService invoiceService = new InvoiceService(ids, clock);
    public final OrderService orderService = new OrderService(productRepository, orderRepository,
            BillingService.createDefault(), invoiceService, ids, clock);

    public Product product(String name, ProductCategory category, String price, int stock) {
        return productService.addProduct(name, category, new BigDecimal(price), stock);
    }

    public Customer customer() {
        return customerService.register("991234567V", "Nimal Perera", "0771234567",
                "No. 12, Galle Road, Colombo 03", "nimal@example.com", "nimal123");
    }

    public Customer otherCustomer() {
        return customerService.register("200012345678", "Ayesha Fernando", "0719876543",
                "45/2, Kandy Road, Kadawatha", "ayesha@example.com", "ayesha123");
    }

    public ShoppingCart cartWith(Product product, int quantity) {
        ShoppingCart cart = new ShoppingCart();
        orderService.addToCart(cart, product.getProductId(), quantity);
        return cart;
    }

    public LocalDate tomorrow() {
        return TODAY.plusDays(1);
    }
}
