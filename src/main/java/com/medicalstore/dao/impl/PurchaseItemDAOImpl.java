package com.medicalstore.dao.impl;

import com.medicalstore.configuration.DBconnection;
import com.medicalstore.dao.PurchaseItemDAO;
import com.medicalstore.model.PurchaseItem;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class PurchaseItemDAOImpl implements PurchaseItemDAO {

    private static final String INSERT_SQL = """
            INSERT INTO Purchase_Items
                (PurchaseID, MedicineID, Quantity, PurchasePrice, Subtotal)
            VALUES (?, ?, ?, ?, ?)
            """;

    private static final String UPDATE_SQL = """
            UPDATE Purchase_Items
            SET PurchaseID = ?,
                MedicineID = ?,
                Quantity = ?,
                PurchasePrice = ?,
                Subtotal = ?
            WHERE PurchaseItemID = ?
            """;

    private static final String DELETE_SQL =
            "DELETE FROM Purchase_Items WHERE PurchaseItemID = ?";

    private static final String SELECT_COLUMNS = """
            SELECT PurchaseItemID, PurchaseID, MedicineID,
                   Quantity, PurchasePrice, Subtotal
            FROM Purchase_Items
            """;

    private static final String SELECT_BY_ID_SQL =
            SELECT_COLUMNS + " WHERE PurchaseItemID = ?";

    private static final String SELECT_ALL_SQL =
            SELECT_COLUMNS + " ORDER BY PurchaseItemID";

    private static final String SELECT_BY_PURCHASE_SQL = SELECT_COLUMNS + """
             WHERE PurchaseID = ?
             ORDER BY PurchaseItemID
            """;

    private static final String SELECT_BY_MEDICINE_SQL = SELECT_COLUMNS + """
             WHERE MedicineID = ?
             ORDER BY PurchaseItemID
            """;

    /**
     * Maps one database row to a PurchaseItem object.
     */
    private PurchaseItem mapPurchaseItem(ResultSet rs)
            throws SQLException {

        PurchaseItem item = new PurchaseItem();

        item.setPurchaseItemID(rs.getInt("PurchaseItemID"));
        item.setPurchaseID(rs.getInt("PurchaseID"));
        item.setMedicineID(rs.getInt("MedicineID"));
        item.setQuantity(rs.getInt("Quantity"));
        item.setPurchasePrice(rs.getBigDecimal("PurchasePrice"));
        item.setSubtotal(rs.getBigDecimal("Subtotal"));

        return item;
    }

    /**
     * Inserts a purchase item and assigns its generated ID.
     */
    @Override
    public boolean add(PurchaseItem purchaseItem) throws SQLException {
        validatePurchaseItem(purchaseItem);

        try (Connection connection = DBconnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     INSERT_SQL, Statement.RETURN_GENERATED_KEYS)) {

            bindPurchaseItemFields(statement, purchaseItem);

            int affectedRows = statement.executeUpdate();

            if (affectedRows != 1) {
                return false;
            }

            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException(
                            "Purchase item was inserted, but no generated ID was returned.");
                }

                purchaseItem.setPurchaseItemID(keys.getInt(1));
            }

            return true;
        }
    }

    /**
     * Updates an existing purchase item.
     */
    @Override
    public boolean update(PurchaseItem purchaseItem) throws SQLException {
        validatePurchaseItem(purchaseItem);

        if (purchaseItem.getPurchaseItemID() <= 0) {
            throw new IllegalArgumentException(
                    "Purchase item ID must be greater than zero.");
        }

        try (Connection connection = DBconnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(UPDATE_SQL)) {

            bindPurchaseItemFields(statement, purchaseItem);
            statement.setInt(6, purchaseItem.getPurchaseItemID());

            return statement.executeUpdate() > 0;
        }
    }

    /**
     * Deletes a purchase item by its ID.
     */
    @Override
    public boolean deleteById(int purchaseItemID) throws SQLException {
        if (purchaseItemID <= 0) {
            throw new IllegalArgumentException(
                    "Purchase item ID must be greater than zero.");
        }

        try (Connection connection = DBconnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(DELETE_SQL)) {

            statement.setInt(1, purchaseItemID);

            return statement.executeUpdate() > 0;
        }
    }

    /**
     * Retrieves a purchase item by its ID.
     */
    @Override
    public Optional<PurchaseItem> getById(int purchaseItemID)
            throws SQLException {

        if (purchaseItemID <= 0) {
            throw new IllegalArgumentException(
                    "Purchase item ID must be greater than zero.");
        }

        try (Connection connection = DBconnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(SELECT_BY_ID_SQL)) {

            statement.setInt(1, purchaseItemID);

            try (ResultSet rs = statement.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapPurchaseItem(rs));
                }

                return Optional.empty();
            }
        }
    }

    /**
     * Retrieves all purchase items in ID order.
     */
    @Override
    public List<PurchaseItem> getAll() throws SQLException {
        List<PurchaseItem> items = new ArrayList<>();

        try (Connection connection = DBconnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(SELECT_ALL_SQL);
             ResultSet rs = statement.executeQuery()) {

            while (rs.next()) {
                items.add(mapPurchaseItem(rs));
            }
        }

        return items;
    }

    /**
     * Retrieves all items belonging to a particular purchase.
     */
    @Override
    public List<PurchaseItem> getByPurchaseId(int purchaseID)
            throws SQLException {

        if (purchaseID <= 0) {
            throw new IllegalArgumentException(
                    "Purchase ID must be greater than zero.");
        }

        return getByForeignKey(SELECT_BY_PURCHASE_SQL, purchaseID);
    }

    /**
     * Retrieves all purchase items associated with a particular medicine.
     */
    @Override
    public List<PurchaseItem> getByMedicineId(int medicineID)
            throws SQLException {

        if (medicineID <= 0) {
            throw new IllegalArgumentException(
                    "Medicine ID must be greater than zero.");
        }

        return getByForeignKey(SELECT_BY_MEDICINE_SQL, medicineID);
    }

    /**
     * Shared helper for queries that use one foreign-key parameter.
     */
    private List<PurchaseItem> getByForeignKey(String sql, int id)
            throws SQLException {

        List<PurchaseItem> items = new ArrayList<>();

        try (Connection connection = DBconnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setInt(1, id);

            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    items.add(mapPurchaseItem(rs));
                }
            }
        }

        return items;
    }

    /**
     * Binds the five writable fields in INSERT and UPDATE order.
     * UPDATE uses parameter six for PurchaseItemID.
     */
    private void bindPurchaseItemFields(
            PreparedStatement statement, PurchaseItem purchaseItem)
            throws SQLException {

        statement.setInt(1, purchaseItem.getPurchaseID());
        statement.setInt(2, purchaseItem.getMedicineID());
        statement.setInt(3, purchaseItem.getQuantity());
        statement.setBigDecimal(4, purchaseItem.getPurchasePrice());
        statement.setBigDecimal(5, purchaseItem.getSubtotal());
    }

    /**
     * Validates purchase-item values against the database constraints.
     */
    private void validatePurchaseItem(PurchaseItem purchaseItem) {
        if (purchaseItem == null) {
            throw new IllegalArgumentException(
                    "Purchase item cannot be null.");
        }

        if (purchaseItem.getPurchaseID() <= 0) {
            throw new IllegalArgumentException(
                    "Purchase ID must be greater than zero.");
        }

        if (purchaseItem.getMedicineID() <= 0) {
            throw new IllegalArgumentException(
                    "Medicine ID must be greater than zero.");
        }

        if (purchaseItem.getQuantity() <= 0) {
            throw new IllegalArgumentException(
                    "Quantity must be greater than zero.");
        }

        BigDecimal purchasePrice = purchaseItem.getPurchasePrice();

        if (purchasePrice == null || purchasePrice.signum() < 0) {
            throw new IllegalArgumentException(
                    "Purchase price cannot be null or negative.");
        }

        BigDecimal subtotal = purchaseItem.getSubtotal();

        if (subtotal == null || subtotal.signum() < 0) {
            throw new IllegalArgumentException(
                    "Subtotal cannot be null or negative.");
        }
    }
}
