package com.freshmart.ui;

import com.freshmart.service.AdminAuthService;
import com.freshmart.service.CustomerService;
import com.freshmart.service.InvoiceService;
import com.freshmart.service.OrderService;
import com.freshmart.service.ProductService;

/** Bundles the services the menus need, so each menu receives one object. */
public final class AppContext {

    private final ProductService productService;
    private final CustomerService customerService;
    private final OrderService orderService;
    private final InvoiceService invoiceService;
    private final AdminAuthService adminAuthService;

    public AppContext(ProductService productService, CustomerService customerService, OrderService orderService,
                      InvoiceService invoiceService, AdminAuthService adminAuthService) {
        this.productService = productService;
        this.customerService = customerService;
        this.orderService = orderService;
        this.invoiceService = invoiceService;
        this.adminAuthService = adminAuthService;
    }

    public ProductService products() { return productService; }
    public CustomerService customers() { return customerService; }
    public OrderService orders() { return orderService; }
    public InvoiceService invoices() { return invoiceService; }
    public AdminAuthService adminAuth() { return adminAuthService; }
}
