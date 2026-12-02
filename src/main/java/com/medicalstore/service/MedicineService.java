package com.medicalstore.service;

import com.medicalstore.dao.MedicineDAO;
import com.medicalstore.dao.impl.MedicineDAOImpl;
import com.medicalstore.model.Medicine;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/**
 * Service managing medicine catalog operations, validation, and inventory.
 */
public class MedicineService {

    private final MedicineDAO medicineDAO;

    public MedicineService() {
        this(new MedicineDAOImpl());
    }

    public MedicineService(MedicineDAO medicineDAO) {
        this.medicineDAO = medicineDAO;
    }

    public List<Medicine> getAllMedicines() throws SQLException {
        return medicineDAO.getAll();
    }

    public Optional<Medicine> getMedicineById(int medicineID) throws SQLException {
        if (medicineID <= 0) {
            return Optional.empty();
        }
        return medicineDAO.getById(medicineID);
    }

    public List<Medicine> searchMedicines(String keyword) throws SQLException {
        if (keyword == null || keyword.isBlank()) {
            return getAllMedicines();
        }
        return medicineDAO.searchByName(keyword.trim());
    }

    public boolean addMedicine(Medicine medicine) throws SQLException {
        validateMedicine(medicine);
        return medicineDAO.add(medicine);
    }

    public boolean updateMedicine(Medicine medicine) throws SQLException {
        validateMedicine(medicine);
        if (medicine.getMedicineID() <= 0) {
            throw new IllegalArgumentException("Medicine ID must be greater than zero for update.");
        }
        return medicineDAO.update(medicine);
    }

    public boolean deleteMedicine(int medicineID) throws SQLException {
        if (medicineID <= 0) {
            throw new IllegalArgumentException("Medicine ID must be greater than zero.");
        }
        try {
            return medicineDAO.deleteById(medicineID);
        } catch (SQLException ex) {
            // Check for foreign key constraint violation (SQLState 23000 in MySQL)
            if ("23000".equals(ex.getSQLState()) || ex.getErrorCode() == 1451) {
                throw new SQLException("Cannot delete this medicine because it is referenced in past purchase or sale records.", "23000", 1451, ex);
            }
            throw ex;
        }
    }

    private void validateMedicine(Medicine medicine) {
        if (medicine == null) {
            throw new IllegalArgumentException("Medicine cannot be null.");
        }
        if (medicine.getMedicineName() == null || medicine.getMedicineName().isBlank()) {
            throw new IllegalArgumentException("Medicine name is required.");
        }
        BigDecimal price = medicine.getSellingPrice();
        if (price == null || price.signum() < 0) {
            throw new IllegalArgumentException("Selling price cannot be negative.");
        }
        if (medicine.getQuantity() < 0) {
            throw new IllegalArgumentException("Stock quantity cannot be negative.");
        }
    }
}
