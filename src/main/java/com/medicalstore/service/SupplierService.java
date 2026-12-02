package com.medicalstore.service;

import com.medicalstore.dao.SupplierDAO;
import com.medicalstore.dao.impl.SupplierDAOImpl;
import com.medicalstore.model.Supplier;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/**
 * Service managing supplier records and validation.
 */
public class SupplierService {

    private final SupplierDAO supplierDAO;

    public SupplierService() {
        this(new SupplierDAOImpl());
    }

    public SupplierService(SupplierDAO supplierDAO) {
        this.supplierDAO = supplierDAO;
    }

    public List<Supplier> getAllSuppliers() throws SQLException {
        return supplierDAO.getAll();
    }

    public Optional<Supplier> getSupplierById(int supplierID) throws SQLException {
        if (supplierID <= 0) {
            return Optional.empty();
        }
        return supplierDAO.getById(supplierID);
    }

    public List<Supplier> searchSuppliers(String keyword) throws SQLException {
        if (keyword == null || keyword.isBlank()) {
            return getAllSuppliers();
        }
        return supplierDAO.searchByName(keyword.trim());
    }

    public boolean addSupplier(Supplier supplier) throws SQLException {
        validateSupplier(supplier);
        return supplierDAO.add(supplier);
    }

    public boolean updateSupplier(Supplier supplier) throws SQLException {
        validateSupplier(supplier);
        if (supplier.getSupplierID() <= 0) {
            throw new IllegalArgumentException("Supplier ID must be greater than zero for update.");
        }
        return supplierDAO.update(supplier);
    }

    public boolean deleteSupplier(int supplierID) throws SQLException {
        if (supplierID <= 0) {
            throw new IllegalArgumentException("Supplier ID must be greater than zero.");
        }
        try {
            return supplierDAO.deleteById(supplierID);
        } catch (SQLException ex) {
            if ("23000".equals(ex.getSQLState()) || ex.getErrorCode() == 1451) {
                throw new SQLException("Cannot delete this supplier because they are referenced in purchase records.", "23000", 1451, ex);
            }
            throw ex;
        }
    }

    private void validateSupplier(Supplier supplier) {
        if (supplier == null) {
            throw new IllegalArgumentException("Supplier cannot be null.");
        }
        if (supplier.getSupplierName() == null || supplier.getSupplierName().isBlank()) {
            throw new IllegalArgumentException("Supplier name is required.");
        }
    }
}
