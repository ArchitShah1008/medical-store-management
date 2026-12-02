package com.medicalstore.dao.impl;

import com.medicalstore.configuration.DBconnection;
import com.medicalstore.dao.PurchaseDAO;
import com.medicalstore.model.Purchase;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class PurchaseDAOImpl implements PurchaseDAO {

    private static final String INSERT_SQL = """
            INSERT INTO Purchases
                (SupplierID, UserID, PurchaseDate, TotalAmount, PaymentMethod)
            VALUES (?, ?, ?, ?, ?)
            """;

    private static final String UPDATE_SQL = """
            UPDATE Purchases
            SET SupplierID = ?,
                UserID = ?,
                PurchaseDate = ?,
                TotalAmount = ?,
                PaymentMethod = ?
            WHERE PurchaseID = ?
            """;

    private static final String DELETE_SQL =
            "DELETE FROM Purchases WHERE PurchaseID = ?";

    private static final String SELECT_COLUMNS = """
            SELECT PurchaseID, SupplierID, UserID,
                   PurchaseDate, TotalAmount, PaymentMethod
            FROM Purchases
            """;

    private static final String SELECT_BY_ID_SQL =
            SELECT_COLUMNS + " WHERE PurchaseID = ?";

    private static final String SELECT_ALL_SQL =
            SELECT_COLUMNS + " ORDER BY PurchaseID";

    private static final String SELECT_BY_SUPPLIER_SQL = SELECT_COLUMNS + """
             WHERE SupplierID = ?
             ORDER BY PurchaseDate DESC, PurchaseID DESC
            """;

    private static final String SELECT_BY_USER_SQL = SELECT_COLUMNS + """
             WHERE UserID = ?
             ORDER BY PurchaseDate DESC, PurchaseID DESC
            """;

    private static final String SELECT_BY_DATE_RANGE_SQL = SELECT_COLUMNS + """
             WHERE PurchaseDate >= ? AND PurchaseDate <= ?
             ORDER BY PurchaseDate DESC, PurchaseID DESC
            """;

    /**
     * Maps one database row to a Purchase object.
     */
    private Purchase mapPurchase(ResultSet rs) throws SQLException {
        Purchase purchase = new Purchase();

        purchase.setPurchaseID(rs.getInt("PurchaseID"));
        purchase.setSupplierID(rs.getInt("SupplierID"));
        purchase.setUserID(rs.getInt("UserID"));
        purchase.setPurchaseDate(rs.getDate("PurchaseDate"));
        purchase.setTotalAmount(rs.getBigDecimal("TotalAmount"));
        purchase.setPaymentMethod(rs.getString("PaymentMethod"));

        return purchase;
    }

    /**
     * Adds a purchase and assigns its generated ID to the object.
     */
    @Override
    public boolean add(Purchase purchase) throws SQLException {
        validatePurchase(purchase);

        try (Connection connection = DBconnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     INSERT_SQL, Statement.RETURN_GENERATED_KEYS)) {

            bindPurchaseFields(statement, purchase);

            int affectedRows = statement.executeUpdate();

            if (affectedRows != 1) {
                return false;
            }

            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException(
                            "Purchase was inserted, but no generated ID was returned.");
                }

                purchase.setPurchaseID(keys.getInt(1));
            }

            return true;
        }
    }

    /**
     * Updates an existing purchase.
     */
    @Override
    public boolean update(Purchase purchase) throws SQLException {
        validatePurchase(purchase);

        if (purchase.getPurchaseID() <= 0) {
            throw new IllegalArgumentException(
                    "Purchase ID must be greater than zero.");
        }

        try (Connection connection = DBconnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(UPDATE_SQL)) {

            bindPurchaseFields(statement, purchase);
            statement.setInt(6, purchase.getPurchaseID());

            /*
             * Returns true when MySQL reports an affected row.
             * Depending on driver settings, an unchanged existing row
             * may be reported as zero affected rows.
             */
            return statement.executeUpdate() > 0;
        }
    }

    /**
     * Deletes a purchase by its ID.
     * Foreign-key constraints may prevent deletion when related
     * purchase items exist.
     */
    @Override
    public boolean deleteById(int purchaseID) throws SQLException {
        if (purchaseID <= 0) {
            throw new IllegalArgumentException(
                    "Purchase ID must be greater than zero.");
        }

        try (Connection connection = DBconnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(DELETE_SQL)) {

            statement.setInt(1, purchaseID);
            return statement.executeUpdate() > 0;
        }
    }

    /**
     * Retrieves a purchase by its ID.
     */
    @Override
    public Optional<Purchase> getById(int purchaseID)
            throws SQLException {

        if (purchaseID <= 0) {
            throw new IllegalArgumentException(
                    "Purchase ID must be greater than zero.");
        }

        try (Connection connection = DBconnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(SELECT_BY_ID_SQL)) {

            statement.setInt(1, purchaseID);

            try (ResultSet rs = statement.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapPurchase(rs));
                }

                return Optional.empty();
            }
        }
    }

    /**
     * Retrieves all purchases in ID order.
     */
    @Override
    public List<Purchase> getAll() throws SQLException {
        List<Purchase> purchases = new ArrayList<>();

        try (Connection connection = DBconnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(SELECT_ALL_SQL);
             ResultSet rs = statement.executeQuery()) {

            while (rs.next()) {
                purchases.add(mapPurchase(rs));
            }
        }

        return purchases;
    }

    /**
     * Retrieves purchases for a specific supplier.
     */
    @Override
    public List<Purchase> getBySupplierId(int supplierID)
            throws SQLException {

        if (supplierID <= 0) {
            throw new IllegalArgumentException(
                    "Supplier ID must be greater than zero.");
        }

        return getByIdParameter(SELECT_BY_SUPPLIER_SQL, supplierID);
    }

    /**
     * Retrieves purchases created by a specific user.
     */
    @Override
    public List<Purchase> getByUserId(int userID)
            throws SQLException {

        if (userID <= 0) {
            throw new IllegalArgumentException(
                    "User ID must be greater than zero.");
        }

        return getByIdParameter(SELECT_BY_USER_SQL, userID);
    }

    /**
     * Retrieves purchases within an inclusive date range.
     */
    @Override
    public List<Purchase> getByDateRange(
            Date startDate, Date endDate) throws SQLException {

        if (startDate == null || endDate == null) {
            throw new IllegalArgumentException(
                    "Start date and end date cannot be null.");
        }

        if (startDate.after(endDate)) {
            throw new IllegalArgumentException(
                    "Start date cannot be after end date.");
        }

        List<Purchase> purchases = new ArrayList<>();

        try (Connection connection = DBconnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(SELECT_BY_DATE_RANGE_SQL)) {

            statement.setDate(1, startDate);
            statement.setDate(2, endDate);

            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    purchases.add(mapPurchase(rs));
                }
            }
        }

        return purchases;
    }

    /**
     * Shared helper for queries that take one ID parameter.
     */
    private List<Purchase> getByIdParameter(String sql, int id)
            throws SQLException {

        List<Purchase> purchases = new ArrayList<>();

        try (Connection connection = DBconnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setInt(1, id);

            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    purchases.add(mapPurchase(rs));
                }
            }
        }

        return purchases;
    }

    /**
     * Binds the five writable Purchase fields to an INSERT or UPDATE.
     * Parameter six in UPDATE is reserved for PurchaseID.
     */
    private void bindPurchaseFields(
            PreparedStatement statement, Purchase purchase)
            throws SQLException {

        statement.setInt(1, purchase.getSupplierID());
        statement.setInt(2, purchase.getUserID());
        statement.setDate(3, purchase.getPurchaseDate());
        statement.setBigDecimal(4, purchase.getTotalAmount());
        statement.setString(5, purchase.getPaymentMethod());
    }

    /**
     * Validates required purchase data before executing SQL.
     */
    private void validatePurchase(Purchase purchase) {
        if (purchase == null) {
            throw new IllegalArgumentException(
                    "Purchase cannot be null.");
        }

        if (purchase.getSupplierID() <= 0) {
            throw new IllegalArgumentException(
                    "Supplier ID must be greater than zero.");
        }

        if (purchase.getUserID() <= 0) {
            throw new IllegalArgumentException(
                    "User ID must be greater than zero.");
        }

        if (purchase.getPurchaseDate() == null) {
            throw new IllegalArgumentException(
                    "Purchase date cannot be null.");
        }

        if (purchase.getTotalAmount() == null
                || purchase.getTotalAmount().signum() < 0) {
            throw new IllegalArgumentException(
                    "Total amount cannot be null or negative.");
        }

        if (purchase.getPaymentMethod() == null
                || purchase.getPaymentMethod().isBlank()) {
            throw new IllegalArgumentException(
                    "Payment method cannot be null or blank.");
        }
    }
}
