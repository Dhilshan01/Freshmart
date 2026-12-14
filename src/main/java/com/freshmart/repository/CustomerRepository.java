package com.freshmart.repository;

import com.freshmart.model.Customer;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Stores customers in a HashMap keyed by NIC (O(1) average look-up).
 * A second HashMap indexes e-mail -> NIC so login by e-mail and the
 * "e-mail already registered" check are also O(1).
 */
public class CustomerRepository extends InMemoryRepository<Customer> {

    private final Map<String, String> nicByEmail = new HashMap<>();

    @Override
    protected Map<String, Customer> createStore() {
        return new HashMap<>();
    }

    @Override
    protected String getId(Customer customer) {
        return customer.getNic();
    }

    @Override
    public void save(Customer customer) {
        super.save(customer);
        nicByEmail.put(customer.getEmail().toLowerCase(), customer.getNic());
    }

    @Override
    public boolean deleteById(String nic) {
        Optional<Customer> existing = findById(nic);
        existing.ifPresent(c -> nicByEmail.remove(c.getEmail().toLowerCase()));
        return super.deleteById(nic);
    }

    public Optional<Customer> findByEmail(String email) {
        String nic = nicByEmail.get(email.trim().toLowerCase());
        return nic == null ? Optional.empty() : findById(nic);
    }

    public boolean existsByEmail(String email) {
        return nicByEmail.containsKey(email.trim().toLowerCase());
    }

    /** Keeps the e-mail index correct when a customer changes e-mail address. */
    public void updateEmailIndex(String oldEmail, String newEmail, String nic) {
        nicByEmail.remove(oldEmail.toLowerCase());
        nicByEmail.put(newEmail.toLowerCase(), nic);
    }
}
