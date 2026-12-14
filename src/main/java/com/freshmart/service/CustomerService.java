package com.freshmart.service;

import com.freshmart.exception.BusinessRuleException;
import com.freshmart.exception.ValidationException;
import com.freshmart.model.Customer;
import com.freshmart.repository.CustomerRepository;
import com.freshmart.util.IdGenerator;
import com.freshmart.util.Validator;

/** Customer registration and account maintenance. */
public class CustomerService {

    private final CustomerRepository customerRepository;
    private final IdGenerator idGenerator;

    public CustomerService(CustomerRepository customerRepository, IdGenerator idGenerator) {
        this.customerRepository = customerRepository;
        this.idGenerator = idGenerator;
    }

    /**
     * Registers a customer. All five fields required by the brief are validated,
     * and NIC and e-mail must not belong to an existing account.
     */
    public Customer register(String nic, String fullName, String contactNumber,
                             String deliveryAddress, String email, String password) {
        String cleanNic = Validator.nic(nic);
        String cleanName = Validator.fullName(fullName);
        String cleanPhone = Validator.contactNumber(contactNumber);
        String cleanAddress = Validator.address(deliveryAddress);
        String cleanEmail = Validator.email(email);
        String cleanPassword = Validator.password(password);

        if (customerRepository.existsById(cleanNic)) {
            throw new BusinessRuleException("An account with NIC " + cleanNic + " already exists.");
        }
        if (customerRepository.existsByEmail(cleanEmail)) {
            throw new BusinessRuleException("The e-mail " + cleanEmail + " is already registered.");
        }

        Customer customer = new Customer(idGenerator.next("CUS-", 4), cleanNic, cleanName, cleanPhone,
                cleanAddress, cleanEmail, cleanPassword);
        customerRepository.save(customer);
        return customer;
    }

    /** Logs a customer in by e-mail and password. The same message is used for both failures. */
    public Customer login(String email, String password) {
        Customer customer = customerRepository.findByEmail(email == null ? "" : email).orElse(null);
        if (customer == null || !customer.checkPassword(password == null ? "" : password)) {
            throw new ValidationException("Incorrect e-mail or password.");
        }
        return customer;
    }

    /** Updates contact details. A null argument leaves that field unchanged; NIC can never change. */
    public Customer updateProfile(Customer customer, String fullName, String contactNumber,
                                  String deliveryAddress, String email) {
        String name = fullName == null ? customer.getFullName() : Validator.fullName(fullName);
        String phone = contactNumber == null ? customer.getContactNumber() : Validator.contactNumber(contactNumber);
        String address = deliveryAddress == null ? customer.getDeliveryAddress() : Validator.address(deliveryAddress);
        String newEmail = email == null ? customer.getEmail() : Validator.email(email);

        boolean emailChanged = !newEmail.equalsIgnoreCase(customer.getEmail());
        if (emailChanged && customerRepository.existsByEmail(newEmail)) {
            throw new BusinessRuleException("The e-mail " + newEmail + " is already registered.");
        }
        if (emailChanged) {
            customerRepository.updateEmailIndex(customer.getEmail(), newEmail, customer.getNic());
        }
        customer.setFullName(name);
        customer.setContactNumber(phone);
        customer.setDeliveryAddress(address);
        customer.setEmail(newEmail);
        return customer;
    }

    public void changePassword(Customer customer, String currentPassword, String newPassword) {
        if (!customer.checkPassword(currentPassword)) {
            throw new ValidationException("Current password is incorrect.");
        }
        customer.changePassword(Validator.password(newPassword));
    }

    /** Closes an account, but only when no order is still in progress. */
    public void deleteAccount(Customer customer) {
        if (customer.hasActiveOrders()) {
            throw new BusinessRuleException("You have orders in progress. Cancel them or wait for delivery first.");
        }
        customerRepository.deleteById(customer.getNic());
    }

    /** Lets the registration form reject a used NIC as soon as it is typed. */
    public boolean isNicRegistered(String nic) {
        return customerRepository.existsById(nic);
    }

    /** Lets forms reject a used e-mail as soon as it is typed. */
    public boolean isEmailRegistered(String email) {
        return customerRepository.existsByEmail(email);
    }

    public int countCustomers() {
        return customerRepository.count();
    }
}
