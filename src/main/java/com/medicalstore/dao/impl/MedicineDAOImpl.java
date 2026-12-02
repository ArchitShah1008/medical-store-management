package com.medicalstore.dao.impl;

import com.medicalstore.configuration.DBconnection;
import com.medicalstore.dao.MedicineDAO;
import com.medicalstore.model.Medicine;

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

public class MedicineDAOImpl implements MedicineDAO {

    private static final String INSERT_SQL = """
            INSERT INTO Medicines
                (MedicineName, Manufacturer, ExpiryDate, SellingPrice, Quantity)
            VALUES (?, ?, ?, ?, ?)
            """;

    private static final String UPDATE_SQL = """
            UPDATE Medicines
            SET MedicineName = ?,
                Manufacturer = ?,
                ExpiryDate = ?,
                SellingPrice = ?,
                Quantity = ?
            WHERE MedicineID = ?
            """;

    private static final String DELETE_SQL =
            "DELETE FROM Medicines WHERE MedicineID = ?";

    private static final String SELECT_COLUMNS = """
            SELECT MedicineID, MedicineName, Manufacturer,
                   ExpiryDate, SellingPrice, Quantity
            FROM Medicines
            """;

    private static final String SELECT_BY_ID_SQL =
            SELECT_COLUMNS + " WHERE MedicineID = ?";

    private static final String SELECT_ALL_SQL =
            SELECT_COLUMNS + " ORDER BY MedicineID";

    private static final String SEARCH_BY_NAME_SQL = SELECT_COLUMNS + """
             WHERE MedicineName LIKE ?
             ORDER BY MedicineName, MedicineID
            """;

    private static final String UPDATE_STOCK_SQL = """
            UPDATE Medicines
            SET Quantity = ?
            WHERE MedicineID = ?
            """;

    /**
     * Maps one database row to a Medicine object.
     */
    private Medicine mapMedicine(ResultSet rs) throws SQLException {
        Medicine medicine = new Medicine();

        medicine.setMedicineID(rs.getInt("MedicineID"));
        medicine.setMedicineName(rs.getString("MedicineName"));
        medicine.setManufacturer(rs.getString("Manufacturer"));
        medicine.setExpiryDate(rs.getDate("ExpiryDate"));
        medicine.setSellingPrice(rs.getBigDecimal("SellingPrice"));
        medicine.setQuantity(rs.getInt("Quantity"));

        return medicine;
    }

    /**
     * Inserts a medicine and assigns its generated ID.
     */
    @Override
    public boolean add(Medicine medicine) throws SQLException {
        validateMedicine(medicine);

        try (Connection connection = DBconnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     INSERT_SQL, Statement.RETURN_GENERATED_KEYS)) {

            bindMedicineFields(statement, medicine);

            int affectedRows = statement.executeUpdate();

            if (affectedRows != 1) {
                return false;
            }

            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException(
                            "Medicine was inserted, but no generated ID was returned.");
                }

                medicine.setMedicineID(keys.getInt(1));
            }

            return true;
        }
    }

    /**
     * Updates an existing medicine.
     */
    @Override
    public boolean update(Medicine medicine) throws SQLException {
        validateMedicine(medicine);

        if (medicine.getMedicineID() <= 0) {
            throw new IllegalArgumentException(
                    "Medicine ID must be greater than zero.");
        }

        try (Connection connection = DBconnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(UPDATE_SQL)) {

            bindMedicineFields(statement, medicine);
            statement.setInt(6, medicine.getMedicineID());

            return statement.executeUpdate() > 0;
        }
    }

    /**
     * Deletes a medicine by its ID.
     * Foreign-key constraints may prevent deletion if purchase or sale
     * items reference this medicine.
     */
    @Override
    public boolean deleteById(int medicineID) throws SQLException {
        if (medicineID <= 0) {
            throw new IllegalArgumentException(
                    "Medicine ID must be greater than zero.");
        }

        try (Connection connection = DBconnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(DELETE_SQL)) {

            statement.setInt(1, medicineID);

            return statement.executeUpdate() > 0;
        }
    }

    /**
     * Retrieves a medicine by its ID.
     */
    @Override
    public Optional<Medicine> getById(int medicineID)
            throws SQLException {

        if (medicineID <= 0) {
            throw new IllegalArgumentException(
                    "Medicine ID must be greater than zero.");
        }

        try (Connection connection = DBconnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(SELECT_BY_ID_SQL)) {

            statement.setInt(1, medicineID);

            try (ResultSet rs = statement.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapMedicine(rs));
                }

                return Optional.empty();
            }
        }
    }

    /**
     * Retrieves all medicines in ID order.
     */
    @Override
    public List<Medicine> getAll() throws SQLException {
        List<Medicine> medicines = new ArrayList<>();

        try (Connection connection = DBconnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(SELECT_ALL_SQL);
             ResultSet rs = statement.executeQuery()) {

            while (rs.next()) {
                medicines.add(mapMedicine(rs));
            }
        }

        return medicines;
    }

    /**
     * Searches medicine names using a case-insensitive LIKE query
     * under typical MySQL case-insensitive collations.
     */
    @Override
    public List<Medicine> searchByName(String keyword)
            throws SQLException {

        if (keyword == null || keyword.isBlank()) {
            throw new IllegalArgumentException(
                    "Search keyword cannot be null or blank.");
        }

        List<Medicine> medicines = new ArrayList<>();

        try (Connection connection = DBconnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(SEARCH_BY_NAME_SQL)) {

            statement.setString(1, "%" + keyword.trim() + "%");

            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    medicines.add(mapMedicine(rs));
                }
            }
        }

        return medicines;
    }

    /**
     * Sets the stock quantity for a medicine.
     */
    @Override
    public boolean updateStock(int medicineID, int newQuantity)
            throws SQLException {

        if (medicineID <= 0) {
            throw new IllegalArgumentException(
                    "Medicine ID must be greater than zero.");
        }

        if (newQuantity < 0) {
            throw new IllegalArgumentException(
                    "Stock quantity cannot be negative.");
        }

        try (Connection connection = DBconnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(UPDATE_STOCK_SQL)) {

            statement.setInt(1, newQuantity);
            statement.setInt(2, medicineID);

            return statement.executeUpdate() > 0;
        }
    }

    /**
     * Binds the five writable Medicine fields in INSERT and UPDATE order.
     * UPDATE uses parameter six for MedicineID.
     */
    private void bindMedicineFields(
            PreparedStatement statement, Medicine medicine)
            throws SQLException {

        statement.setString(1, medicine.getMedicineName());
        statement.setString(2, medicine.getManufacturer());
        statement.setDate(3, medicine.getExpiryDate());
        statement.setBigDecimal(4, medicine.getSellingPrice());
        statement.setInt(5, medicine.getQuantity());
    }

    /**
     * Validates values against the supplied Medicines table constraints.
     */
    private void validateMedicine(Medicine medicine) {
        if (medicine == null) {
            throw new IllegalArgumentException(
                    "Medicine cannot be null.");
        }

        if (medicine.getMedicineName() == null
                || medicine.getMedicineName().isBlank()) {
            throw new IllegalArgumentException(
                    "Medicine name cannot be null or blank.");
        }

        BigDecimal sellingPrice = medicine.getSellingPrice();

        if (sellingPrice == null || sellingPrice.signum() < 0) {
            throw new IllegalArgumentException(
                    "Selling price cannot be null or negative.");
        }

        if (medicine.getQuantity() < 0) {
            throw new IllegalArgumentException(
                    "Stock quantity cannot be negative.");
        }
    }
}
