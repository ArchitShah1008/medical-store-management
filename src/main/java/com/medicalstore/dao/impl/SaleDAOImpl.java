package com.medicalstore.dao.impl;

import com.medicalstore.configuration.DBconnection;
import com.medicalstore.dao.SaleDAO;
import com.medicalstore.model.Sale;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class SaleDAOImpl implements SaleDAO {

    private static final String INSERT_SQL = """
            INSERT INTO Sales
                (CustomerID, UserID, SaleDate, Discount, TotalAmount)
            VALUES (?, ?, ?, ?, ?)
            """;

    private static final String UPDATE_SQL = """
            UPDATE Sales
            SET CustomerID = ?,
                UserID = ?,
                SaleDate = ?,
                Discount = ?,
                TotalAmount = ?
            WHERE SaleID = ?
            """;

    private static final String DELETE_SQL =
            "DELETE FROM Sales WHERE SaleID = ?";

    private static final String SELECT_COLUMNS = """
            SELECT SaleID, CustomerID, UserID,
                   SaleDate, TotalAmount, Discount
            FROM Sales
            """;

    private static final String SELECT_BY_ID_SQL =
            SELECT_COLUMNS + " WHERE SaleID = ?";

    private static final String SELECT_ALL_SQL =
            SELECT_COLUMNS + " ORDER BY SaleID";

    private static final String SELECT_BY_CUSTOMER_SQL = SELECT_COLUMNS + """
             WHERE CustomerID = ?
             ORDER BY SaleDate DESC, SaleID DESC
            """;

    private static final String SELECT_BY_USER_SQL = SELECT_COLUMNS + """
             WHERE UserID = ?
             ORDER BY SaleDate DESC, SaleID DESC
            """;

    /**
     * Maps one database row to a Sale object.
     */
    private Sale mapSale(ResultSet rs) throws SQLException {
        Sale sale = new Sale();

        sale.setSaleID(rs.getInt("SaleID"));
        sale.setCustomerID(rs.getInt("CustomerID"));
        sale.setUserID(rs.getInt("UserID"));
        sale.setSaleDate(rs.getDate("SaleDate"));
        sale.setTotalAmount(rs.getBigDecimal("TotalAmount"));
        sale.setDiscount(rs.getBigDecimal("Discount"));

        return sale;
    }

    /**
     * Inserts a sale and assigns its generated ID to the object.
     */
    @Override
    public boolean add(Sale sale) throws SQLException {
        validateSale(sale);

        try (Connection connection = DBconnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     INSERT_SQL, Statement.RETURN_GENERATED_KEYS)) {

            bindSaleFields(statement, sale);

            int affectedRows = statement.executeUpdate();

            if (affectedRows != 1) {
                return false;
            }

            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException(
                            "Sale was inserted, but no generated ID was returned.");
                }

                sale.setSaleID(keys.getInt(1));
            }

            return true;
        }
    }

    /**
     * Updates an existing sale.
     */
    @Override
    public boolean update(Sale sale) throws SQLException {
        validateSale(sale);

        if (sale.getSaleID() <= 0) {
            throw new IllegalArgumentException(
                    "Sale ID must be greater than zero.");
        }

        try (Connection connection = DBconnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(UPDATE_SQL)) {

            bindSaleFields(statement, sale);
            statement.setInt(6, sale.getSaleID());

            return statement.executeUpdate() > 0;
        }
    }

    /**
     * Deletes a sale by its ID.
     * Foreign-key constraints may prevent deletion when sale items exist.
     */
    @Override
    public boolean deleteById(int saleID) throws SQLException {
        if (saleID <= 0) {
            throw new IllegalArgumentException(
                    "Sale ID must be greater than zero.");
        }

        try (Connection connection = DBconnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(DELETE_SQL)) {

            statement.setInt(1, saleID);

            return statement.executeUpdate() > 0;
        }
    }

    /**
     * Retrieves a sale by its ID.
     */
    @Override
    public Optional<Sale> getById(int saleID) throws SQLException {
        if (saleID <= 0) {
            throw new IllegalArgumentException(
                    "Sale ID must be greater than zero.");
        }

        try (Connection connection = DBconnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(SELECT_BY_ID_SQL)) {

            statement.setInt(1, saleID);

            try (ResultSet rs = statement.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapSale(rs));
                }

                return Optional.empty();
            }
        }
    }

    /**
     * Retrieves all sales in ID order.
     */
    @Override
    public List<Sale> getAll() throws SQLException {
        List<Sale> sales = new ArrayList<>();

        try (Connection connection = DBconnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(SELECT_ALL_SQL);
             ResultSet rs = statement.executeQuery()) {

            while (rs.next()) {
                sales.add(mapSale(rs));
            }
        }

        return sales;
    }

    /**
     * Retrieves sales belonging to a specific customer.
     */
    @Override
    public List<Sale> getByCustomerId(int customerID)
            throws SQLException {

        if (customerID <= 0) {
            throw new IllegalArgumentException(
                    "Customer ID must be greater than zero.");
        }

        return getByForeignKey(SELECT_BY_CUSTOMER_SQL, customerID);
    }

    /**
     * Retrieves sales created by a specific user.
     */
    @Override
    public List<Sale> getByUserId(int userID) throws SQLException {
        if (userID <= 0) {
            throw new IllegalArgumentException(
                    "User ID must be greater than zero.");
        }

        return getByForeignKey(SELECT_BY_USER_SQL, userID);
    }

    /**
     * Shared helper for queries that use one foreign-key parameter.
     */
    private List<Sale> getByForeignKey(String sql, int id)
            throws SQLException {

        List<Sale> sales = new ArrayList<>();

        try (Connection connection = DBconnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setInt(1, id);

            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    sales.add(mapSale(rs));
                }
            }
        }

        return sales;
    }

    /**
     * Binds the five writable Sale fields in INSERT and UPDATE order.
     * UPDATE uses parameter six for SaleID.
     */
    private void bindSaleFields(
            PreparedStatement statement, Sale sale)
            throws SQLException {

        statement.setInt(1, sale.getCustomerID());
        statement.setInt(2, sale.getUserID());
        statement.setDate(3, sale.getSaleDate());
        statement.setBigDecimal(4, sale.getDiscount());
        statement.setBigDecimal(5, sale.getTotalAmount());
    }

    /**
     * Validates required fields and numeric values against the schema.
     */
    private void validateSale(Sale sale) {
        if (sale == null) {
            throw new IllegalArgumentException(
                    "Sale cannot be null.");
        }

        if (sale.getCustomerID() <= 0) {
            throw new IllegalArgumentException(
                    "Customer ID must be greater than zero.");
        }

        if (sale.getUserID() <= 0) {
            throw new IllegalArgumentException(
                    "User ID must be greater than zero.");
        }

        Date saleDate = sale.getSaleDate();

        if (saleDate == null) {
            throw new IllegalArgumentException(
                    "Sale date cannot be null.");
        }

        BigDecimal discount = sale.getDiscount();

        if (discount == null || discount.signum() < 0) {
            throw new IllegalArgumentException(
                    "Discount cannot be null or negative.");
        }

        BigDecimal totalAmount = sale.getTotalAmount();

        if (totalAmount == null || totalAmount.signum() < 0) {
            throw new IllegalArgumentException(
                    "Total amount cannot be null or negative.");
        }
    }
}
