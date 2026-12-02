package com.medicalstore.service;

import com.medicalstore.dao.CustomerDAO;
import com.medicalstore.dao.impl.CustomerDAOImpl;
import com.medicalstore.model.Customer;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/**
 * Service managing customer records and validation.
 */
public class CustomerService {

    private final CustomerDAO customerDAO;

    public CustomerService() {
        this(new CustomerDAOImpl());
    }

    public CustomerService(CustomerDAO customerDAO) {
        this.customerDAO = customerDAO;
    }

    public List<Customer> getAllCustomers() throws SQLException {
        return customerDAO.getAll();
    }

    public Optional<Customer> getCustomerById(int customerID) throws SQLException {
        if (customerID <= 0) {
            return Optional.empty();
        }
        return customerDAO.getById(customerID);
    }

    public List<Customer> searchCustomers(String keyword) throws SQLException {
        if (keyword == null || keyword.isBlank()) {
            return getAllCustomers();
        }
        return customerDAO.searchByName(keyword.trim());
    }

    public boolean addCustomer(Customer customer) throws SQLException {
        validateCustomer(customer);
        return customerDAO.add(customer);
    }

    public boolean updateCustomer(Customer customer) throws SQLException {
        validateCustomer(customer);
        if (customer.getCustomerID() <= 0) {
            throw new IllegalArgumentException("Customer ID must be greater than zero for update.");
        }
        return customerDAO.update(customer);
    }

    public boolean deleteCustomer(int customerID) throws SQLException {
        if (customerID <= 0) {
            throw new IllegalArgumentException("Customer ID must be greater than zero.");
        }
        try {
            return customerDAO.deleteById(customerID);
        } catch (SQLException ex) {
            if ("23000".equals(ex.getSQLState()) || ex.getErrorCode() == 1451) {
                throw new SQLException("Cannot delete this customer because they are referenced in sale records.", "23000", 1451, ex);
            }
            throw ex;
        }
    }

    private void validateCustomer(Customer customer) {
        if (customer == null) {
            throw new IllegalArgumentException("Customer cannot be null.");
        }
        if (customer.getCustomerName() == null || customer.getCustomerName().isBlank()) {
            throw new IllegalArgumentException("Customer name is required.");
        }
    }
}
