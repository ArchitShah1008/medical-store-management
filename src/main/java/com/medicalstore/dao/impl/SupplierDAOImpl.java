package com.medicalstore.dao.impl;

import com.medicalstore.configuration.DBconnection;
import com.medicalstore.dao.SupplierDAO;
import com.medicalstore.model.Supplier;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class SupplierDAOImpl implements SupplierDAO {

    private static final String INSERT_SQL = """
            INSERT INTO Suppliers
                (SupplierName, ContactPerson, Phone, Email, Address)
            VALUES (?, ?, ?, ?, ?)
            """;

    private static final String UPDATE_SQL = """
            UPDATE Suppliers
            SET SupplierName = ?,
                ContactPerson = ?,
                Phone = ?,
                Email = ?,
                Address = ?
            WHERE SupplierID = ?
            """;

    private static final String DELETE_SQL =
            "DELETE FROM Suppliers WHERE SupplierID = ?";

    private static final String SELECT_COLUMNS = """
            SELECT SupplierID, SupplierName, ContactPerson,
                   Phone, Email, Address
            FROM Suppliers
            """;

    private static final String SELECT_BY_ID_SQL =
            SELECT_COLUMNS + " WHERE SupplierID = ?";

    private static final String SELECT_ALL_SQL =
            SELECT_COLUMNS + " ORDER BY SupplierID";

    private static final String SEARCH_BY_NAME_SQL = SELECT_COLUMNS + """
             WHERE SupplierName LIKE ?
             ORDER BY SupplierName, SupplierID
            """;

    /**
     * Maps one database row to a Supplier object.
     */
    private Supplier mapSupplier(ResultSet rs) throws SQLException {
        Supplier supplier = new Supplier();

        supplier.setSupplierID(rs.getInt("SupplierID"));
        supplier.setSupplierName(rs.getString("SupplierName"));
        supplier.setContactPerson(rs.getString("ContactPerson"));
        supplier.setPhone(rs.getString("Phone"));
        supplier.setEmail(rs.getString("Email"));
        supplier.setAddress(rs.getString("Address"));

        return supplier;
    }

    /**
     * Inserts a supplier and assigns its generated ID.
     */
    @Override
    public boolean add(Supplier supplier) throws SQLException {
        validateSupplier(supplier);

        try (Connection connection = DBconnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     INSERT_SQL, Statement.RETURN_GENERATED_KEYS)) {

            bindSupplierFields(statement, supplier);

            int affectedRows = statement.executeUpdate();

            if (affectedRows != 1) {
                return false;
            }

            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException(
                            "Supplier was inserted, but no generated ID was returned.");
                }

                supplier.setSupplierID(keys.getInt(1));
            }

            return true;
        }
    }

    /**
     * Updates an existing supplier.
     */
    @Override
    public boolean update(Supplier supplier) throws SQLException {
        validateSupplier(supplier);

        if (supplier.getSupplierID() <= 0) {
            throw new IllegalArgumentException(
                    "Supplier ID must be greater than zero.");
        }

        try (Connection connection = DBconnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(UPDATE_SQL)) {

            bindSupplierFields(statement, supplier);
            statement.setInt(6, supplier.getSupplierID());

            return statement.executeUpdate() > 0;
        }
    }

    /**
     * Deletes a supplier by its ID.
     * Foreign-key constraints may prevent deletion if purchases reference it.
     */
    @Override
    public boolean deleteById(int supplierID) throws SQLException {
        if (supplierID <= 0) {
            throw new IllegalArgumentException(
                    "Supplier ID must be greater than zero.");
        }

        try (Connection connection = DBconnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(DELETE_SQL)) {

            statement.setInt(1, supplierID);

            return statement.executeUpdate() > 0;
        }
    }

    /**
     * Retrieves a supplier by its ID.
     */
    @Override
    public Optional<Supplier> getById(int supplierID)
            throws SQLException {

        if (supplierID <= 0) {
            throw new IllegalArgumentException(
                    "Supplier ID must be greater than zero.");
        }

        try (Connection connection = DBconnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(SELECT_BY_ID_SQL)) {

            statement.setInt(1, supplierID);

            try (ResultSet rs = statement.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapSupplier(rs));
                }

                return Optional.empty();
            }
        }
    }

    /**
     * Retrieves all suppliers in ID order.
     */
    @Override
    public List<Supplier> getAll() throws SQLException {
        List<Supplier> suppliers = new ArrayList<>();

        try (Connection connection = DBconnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(SELECT_ALL_SQL);
             ResultSet rs = statement.executeQuery()) {

            while (rs.next()) {
                suppliers.add(mapSupplier(rs));
            }
        }

        return suppliers;
    }

    /**
     * Searches supplier names using a LIKE query.
     * Case sensitivity depends on the MySQL column collation.
     */
    @Override
    public List<Supplier> searchByName(String keyword)
            throws SQLException {

        if (keyword == null || keyword.isBlank()) {
            throw new IllegalArgumentException(
                    "Search keyword cannot be null or blank.");
        }

        List<Supplier> suppliers = new ArrayList<>();

        try (Connection connection = DBconnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(SEARCH_BY_NAME_SQL)) {

            statement.setString(1, "%" + keyword.trim() + "%");

            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    suppliers.add(mapSupplier(rs));
                }
            }
        }

        return suppliers;
    }

    /**
     * Binds the five writable supplier fields in INSERT and UPDATE order.
     * UPDATE uses parameter six for SupplierID.
     */
    private void bindSupplierFields(
            PreparedStatement statement, Supplier supplier)
            throws SQLException {

        statement.setString(1, supplier.getSupplierName());
        statement.setString(2, supplier.getContactPerson());
        statement.setString(3, supplier.getPhone());
        statement.setString(4, supplier.getEmail());
        statement.setString(5, supplier.getAddress());
    }

    /**
     * Validates the required supplier name.
     * Other fields are nullable in the supplied database schema.
     */
    private void validateSupplier(Supplier supplier) {
        if (supplier == null) {
            throw new IllegalArgumentException(
                    "Supplier cannot be null.");
        }

        if (supplier.getSupplierName() == null
                || supplier.getSupplierName().isBlank()) {
            throw new IllegalArgumentException(
                    "Supplier name cannot be null or blank.");
        }
    }
}
