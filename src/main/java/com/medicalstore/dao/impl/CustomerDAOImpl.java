package com.medicalstore.dao.impl;

import com.medicalstore.configuration.DBconnection;
import com.medicalstore.dao.CustomerDAO;
import com.medicalstore.model.Customer;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class CustomerDAOImpl implements CustomerDAO {

    private static final String INSERT_SQL = """
            INSERT INTO Customers
                (CustomerName, Phone, Email, Address)
            VALUES (?, ?, ?, ?)
            """;

    private static final String UPDATE_SQL = """
            UPDATE Customers
            SET CustomerName = ?,
                Phone = ?,
                Email = ?,
                Address = ?
            WHERE CustomerID = ?
            """;

    private static final String DELETE_SQL =
            "DELETE FROM Customers WHERE CustomerID = ?";

    private static final String SELECT_COLUMNS = """
            SELECT CustomerID, CustomerName, Phone, Email, Address
            FROM Customers
            """;

    private static final String SELECT_BY_ID_SQL =
            SELECT_COLUMNS + " WHERE CustomerID = ?";

    private static final String SELECT_ALL_SQL =
            SELECT_COLUMNS + " ORDER BY CustomerID";

    private static final String SEARCH_BY_NAME_SQL = SELECT_COLUMNS + """
             WHERE CustomerName LIKE ?
             ORDER BY CustomerName, CustomerID
            """;

    /**
     * Maps one database row to a Customer object.
     */
    private Customer mapCustomer(ResultSet rs) throws SQLException {
        Customer customer = new Customer();

        customer.setCustomerID(rs.getInt("CustomerID"));
        customer.setCustomerName(rs.getString("CustomerName"));
        customer.setPhone(rs.getString("Phone"));
        customer.setEmail(rs.getString("Email"));
        customer.setAddress(rs.getString("Address"));

        return customer;
    }

    /**
     * Inserts a customer and assigns its generated ID.
     */
    @Override
    public boolean add(Customer customer) throws SQLException {
        validateCustomer(customer);

        try (Connection connection = DBconnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     INSERT_SQL, Statement.RETURN_GENERATED_KEYS)) {

            bindCustomerFields(statement, customer);

            int affectedRows = statement.executeUpdate();

            if (affectedRows != 1) {
                return false;
            }

            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException(
                            "Customer was inserted, but no generated ID was returned.");
                }

                customer.setCustomerID(keys.getInt(1));
            }

            return true;
        }
    }

    /**
     * Updates an existing customer.
     */
    @Override
    public boolean update(Customer customer) throws SQLException {
        validateCustomer(customer);

        if (customer.getCustomerID() <= 0) {
            throw new IllegalArgumentException(
                    "Customer ID must be greater than zero.");
        }

        try (Connection connection = DBconnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(UPDATE_SQL)) {

            bindCustomerFields(statement, customer);
            statement.setInt(5, customer.getCustomerID());

            return statement.executeUpdate() > 0;
        }
    }

    /**
     * Deletes a customer by its ID.
     * Foreign-key constraints may prevent deletion if sales reference it.
     */
    @Override
    public boolean deleteById(int customerID) throws SQLException {
        if (customerID <= 0) {
            throw new IllegalArgumentException(
                    "Customer ID must be greater than zero.");
        }

        try (Connection connection = DBconnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(DELETE_SQL)) {

            statement.setInt(1, customerID);

            return statement.executeUpdate() > 0;
        }
    }

    /**
     * Retrieves a customer by its ID.
     */
    @Override
    public Optional<Customer> getById(int customerID)
            throws SQLException {

        if (customerID <= 0) {
            throw new IllegalArgumentException(
                    "Customer ID must be greater than zero.");
        }

        try (Connection connection = DBconnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(SELECT_BY_ID_SQL)) {

            statement.setInt(1, customerID);

            try (ResultSet rs = statement.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapCustomer(rs));
                }

                return Optional.empty();
            }
        }
    }

    /**
     * Retrieves all customers in ID order.
     */
    @Override
    public List<Customer> getAll() throws SQLException {
        List<Customer> customers = new ArrayList<>();

        try (Connection connection = DBconnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(SELECT_ALL_SQL);
             ResultSet rs = statement.executeQuery()) {

            while (rs.next()) {
                customers.add(mapCustomer(rs));
            }
        }

        return customers;
    }

    /**
     * Searches customer names using a LIKE query.
     * Case sensitivity depends on the MySQL column collation.
     */
    @Override
    public List<Customer> searchByName(String keyword)
            throws SQLException {

        if (keyword == null || keyword.isBlank()) {
            throw new IllegalArgumentException(
                    "Search keyword cannot be null or blank.");
        }

        List<Customer> customers = new ArrayList<>();

        try (Connection connection = DBconnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(SEARCH_BY_NAME_SQL)) {

            statement.setString(1, "%" + keyword.trim() + "%");

            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    customers.add(mapCustomer(rs));
                }
            }
        }

        return customers;
    }

    /**
     * Binds the four writable customer fields in INSERT and UPDATE order.
     * UPDATE uses parameter five for CustomerID.
     */
    private void bindCustomerFields(
            PreparedStatement statement, Customer customer)
            throws SQLException {

        statement.setString(1, customer.getCustomerName());
        statement.setString(2, customer.getPhone());
        statement.setString(3, customer.getEmail());
        statement.setString(4, customer.getAddress());
    }

    /**
     * Validates the required customer name.
     * Phone, email, and address are nullable in the supplied schema.
     */
    private void validateCustomer(Customer customer) {
        if (customer == null) {
            throw new IllegalArgumentException(
                    "Customer cannot be null.");
        }

        if (customer.getCustomerName() == null
                || customer.getCustomerName().isBlank()) {
            throw new IllegalArgumentException(
                    "Customer name cannot be null or blank.");
        }
    }
}
