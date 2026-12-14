package com.freshmart.ui;

import com.freshmart.exception.BusinessRuleException;
import com.freshmart.model.Administrator;
import com.freshmart.model.Customer;
import com.freshmart.model.ProductCategory;
import com.freshmart.service.ProductSortOrder;
import com.freshmart.util.Validator;

import java.util.List;

/** First screen: log in, register, browse as a guest, or open the administrator area. */
public class MainMenu extends Menu {

    private final AppContext app;

    public MainMenu(ConsoleIO io, AppContext app) {
        super(io);
        this.app = app;
    }

    @Override
    protected String getTitle() {
        return "FRESHMART GROCERY DELIVERY - MAIN MENU";
    }

    @Override
    protected List<MenuOption> getOptions() {
        return List.of(
                new MenuOption("Customer login", this::customerLogin),
                new MenuOption("Register as a new customer", this::register),
                new MenuOption("Browse products (guest)", this::browseAsGuest),
                new MenuOption("Administrator login", this::adminLogin));
    }

    @Override
    protected String getExitLabel() {
        return "Exit";
    }

    @Override
    protected boolean confirmExit() {
        return io.confirm("Exit FreshMart?");
    }

    private void customerLogin() {
        io.printHeader("CUSTOMER LOGIN");
        String email = io.readRequired("E-mail");
        String password = io.readRequired("Password");
        Customer customer = app.customers().login(email, password);
        io.success("Welcome back, " + customer.getFullName() + "!");
        new CustomerMenu(io, app, customer).run();
    }

    /** Each field is validated as it is typed, so a mistake does not restart the whole form. */
    private void register() {
        io.printHeader("CUSTOMER REGISTRATION");
        io.info("All fields are required. Type X to cancel.");
        String nic = io.readValidated("NIC (e.g. 991234567V or 199912345678)", input -> {
            String value = Validator.nic(input);
            if (app.customers().isNicRegistered(value)) {
                throw new BusinessRuleException("An account with NIC " + value + " already exists. Log in instead.");
            }
            return value;
        });
        String name = io.readValidated("Full name", Validator::fullName);
        String phone = io.readValidated("Contact number (e.g. 0771234567)", Validator::contactNumber);
        String address = io.readValidated("Delivery address", Validator::address);
        String email = io.readValidated("E-mail address", input -> {
            String value = Validator.email(input);
            if (app.customers().isEmailRegistered(value)) {
                throw new BusinessRuleException("The e-mail " + value + " is already registered.");
            }
            return value;
        });
        String password = io.readValidated("Password (min " + Validator.MIN_PASSWORD_LENGTH + " characters)",
                Validator::password);

        Customer customer = app.customers().register(nic, name, phone, address, email, password);
        io.success("Account created. Your customer ID is " + customer.getUserId()
                + ". Log in with " + customer.getEmail() + ".");
    }

    private void browseAsGuest() {
        io.printHeader("BROWSE PRODUCTS");
        ProductCategory category = io.chooseEnum("Category", ProductCategory.values());
        TablePrinter.printProducts(io, app.products().browseByCategory(category, ProductSortOrder.BY_NAME), false);
        io.info("Log in or register to place an order.");
    }

    private void adminLogin() {
        io.printHeader("ADMINISTRATOR LOGIN");
        String username = io.readRequired("Username");
        String password = io.readRequired("Password");
        Administrator admin = app.adminAuth().login(username, password);
        io.success("Logged in as " + admin.getFullName() + ".");
        new AdminMenu(io, app, admin).run();
    }
}
