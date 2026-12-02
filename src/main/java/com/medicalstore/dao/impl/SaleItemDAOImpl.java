package com.medicalstore.dao.impl;

import com.medicalstore.configuration.DBconnection;
import com.medicalstore.dao.SaleItemDAO;
import com.medicalstore.model.SaleItem;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class SaleItemDAOImpl implements SaleItemDAO {

    private static final String INSERT_SQL = """
            INSERT INTO Sale_Items
                (SaleID, MedicineID, Quantity, SellingPrice, Subtotal)
            VALUES (?, ?, ?, ?, ?)
            """;

    private static final String UPDATE_SQL = """
            UPDATE Sale_Items
            SET SaleID = ?,
                MedicineID = ?,
                Quantity = ?,
                SellingPrice = ?,
                Subtotal = ?
            WHERE SaleItemID = ?
            """;

    private static final String DELETE_SQL =
            "DELETE FROM Sale_Items WHERE SaleItemID = ?";

    private static final String SELECT_COLUMNS = """
            SELECT SaleItemID, SaleID, MedicineID,
                   Quantity, SellingPrice, Subtotal
            FROM Sale_Items
            """;

    private static final String SELECT_BY_ID_SQL =
            SELECT_COLUMNS + " WHERE SaleItemID = ?";

    private static final String SELECT_ALL_SQL =
            SELECT_COLUMNS + " ORDER BY SaleItemID";

    private static final String SELECT_BY_SALE_SQL = SELECT_COLUMNS + """
             WHERE SaleID = ?
             ORDER BY SaleItemID
            """;

    private static final String SELECT_BY_MEDICINE_SQL = SELECT_COLUMNS + """
             WHERE MedicineID = ?
             ORDER BY SaleItemID
            """;

    /**
     * Maps one database row to a SaleItem object.
     */
    private SaleItem mapSaleItem(ResultSet rs) throws SQLException {
        SaleItem item = new SaleItem();

        item.setSaleItemID(rs.getInt("SaleItemID"));
        item.setSaleID(rs.getInt("SaleID"));
        item.setMedicineID(rs.getInt("MedicineID"));
        item.setQuantity(rs.getInt("Quantity"));
        item.setSellingPrice(rs.getBigDecimal("SellingPrice"));
        item.setSubtotal(rs.getBigDecimal("Subtotal"));

        return item;
    }

    /**
     * Inserts a sale item and assigns its generated ID.
     */
    @Override
    public boolean add(SaleItem saleItem) throws SQLException {
        validateSaleItem(saleItem);

        try (Connection connection = DBconnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     INSERT_SQL, Statement.RETURN_GENERATED_KEYS)) {

            bindSaleItemFields(statement, saleItem);

            int affectedRows = statement.executeUpdate();

            if (affectedRows != 1) {
                return false;
            }

            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException(
                            "Sale item was inserted, but no generated ID was returned.");
                }

                saleItem.setSaleItemID(keys.getInt(1));
            }

            return true;
        }
    }

    /**
     * Updates an existing sale item.
     */
    @Override
    public boolean update(SaleItem saleItem) throws SQLException {
        validateSaleItem(saleItem);

        if (saleItem.getSaleItemID() <= 0) {
            throw new IllegalArgumentException(
                    "Sale item ID must be greater than zero.");
        }

        try (Connection connection = DBconnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(UPDATE_SQL)) {

            bindSaleItemFields(statement, saleItem);
            statement.setInt(6, saleItem.getSaleItemID());

            return statement.executeUpdate() > 0;
        }
    }

    /**
     * Deletes a sale item by its ID.
     */
    @Override
    public boolean deleteById(int saleItemID) throws SQLException {
        if (saleItemID <= 0) {
            throw new IllegalArgumentException(
                    "Sale item ID must be greater than zero.");
        }

        try (Connection connection = DBconnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(DELETE_SQL)) {

            statement.setInt(1, saleItemID);

            return statement.executeUpdate() > 0;
        }
    }

    /**
     * Retrieves a sale item by its ID.
     */
    @Override
    public Optional<SaleItem> getById(int saleItemID)
            throws SQLException {

        if (saleItemID <= 0) {
            throw new IllegalArgumentException(
                    "Sale item ID must be greater than zero.");
        }

        try (Connection connection = DBconnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(SELECT_BY_ID_SQL)) {

            statement.setInt(1, saleItemID);

            try (ResultSet rs = statement.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapSaleItem(rs));
                }

                return Optional.empty();
            }
        }
    }

    /**
     * Retrieves all sale items in ID order.
     */
    @Override
    public List<SaleItem> getAll() throws SQLException {
        List<SaleItem> items = new ArrayList<>();

        try (Connection connection = DBconnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(SELECT_ALL_SQL);
             ResultSet rs = statement.executeQuery()) {

            while (rs.next()) {
                items.add(mapSaleItem(rs));
            }
        }

        return items;
    }

    /**
     * Retrieves all items belonging to a particular sale.
     */
    @Override
    public List<SaleItem> getBySaleId(int saleID) throws SQLException {
        if (saleID <= 0) {
            throw new IllegalArgumentException(
                    "Sale ID must be greater than zero.");
        }

        return getByForeignKey(SELECT_BY_SALE_SQL, saleID);
    }

    /**
     * Retrieves all sale items associated with a particular medicine.
     */
    @Override
    public List<SaleItem> getByMedicineId(int medicineID)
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
    private List<SaleItem> getByForeignKey(String sql, int id)
            throws SQLException {

        List<SaleItem> items = new ArrayList<>();

        try (Connection connection = DBconnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setInt(1, id);

            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    items.add(mapSaleItem(rs));
                }
            }
        }

        return items;
    }

    /**
     * Binds the five writable fields in INSERT and UPDATE order.
     * UPDATE uses parameter six for SaleItemID.
     */
    private void bindSaleItemFields(
            PreparedStatement statement, SaleItem saleItem)
            throws SQLException {

        statement.setInt(1, saleItem.getSaleID());
        statement.setInt(2, saleItem.getMedicineID());
        statement.setInt(3, saleItem.getQuantity());
        statement.setBigDecimal(4, saleItem.getSellingPrice());
        statement.setBigDecimal(5, saleItem.getSubtotal());
    }

    /**
     * Validates sale-item values against the database constraints.
     */
    private void validateSaleItem(SaleItem saleItem) {
        if (saleItem == null) {
            throw new IllegalArgumentException(
                    "Sale item cannot be null.");
        }

        if (saleItem.getSaleID() <= 0) {
            throw new IllegalArgumentException(
                    "Sale ID must be greater than zero.");
        }

        if (saleItem.getMedicineID() <= 0) {
            throw new IllegalArgumentException(
                    "Medicine ID must be greater than zero.");
        }

        if (saleItem.getQuantity() <= 0) {
            throw new IllegalArgumentException(
                    "Quantity must be greater than zero.");
        }

        BigDecimal sellingPrice = saleItem.getSellingPrice();

        if (sellingPrice == null || sellingPrice.signum() < 0) {
            throw new IllegalArgumentException(
                    "Selling price cannot be null or negative.");
        }

        BigDecimal subtotal = saleItem.getSubtotal();

        if (subtotal == null || subtotal.signum() < 0) {
            throw new IllegalArgumentException(
                    "Subtotal cannot be null or negative.");
        }
    }
}
