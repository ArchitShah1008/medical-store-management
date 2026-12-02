package com.medicalstore.service;

import com.medicalstore.configuration.DBconnection;
import com.medicalstore.dao.PurchaseDAO;
import com.medicalstore.dao.PurchaseItemDAO;
import com.medicalstore.dao.impl.PurchaseDAOImpl;
import com.medicalstore.dao.impl.PurchaseItemDAOImpl;
import com.medicalstore.model.Purchase;
import com.medicalstore.model.PurchaseItem;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;
import java.util.Optional;

/**
 * Service managing purchase workflows with atomic transaction boundaries
 * across purchase headers, line items, and inventory stock increments.
 */
public class PurchaseService {

    private final PurchaseDAO purchaseDAO;
    private final PurchaseItemDAO purchaseItemDAO;

    public PurchaseService() {
        this(new PurchaseDAOImpl(), new PurchaseItemDAOImpl());
    }

    public PurchaseService(PurchaseDAO purchaseDAO, PurchaseItemDAO purchaseItemDAO) {
        this.purchaseDAO = purchaseDAO;
        this.purchaseItemDAO = purchaseItemDAO;
    }

    public List<Purchase> getAllPurchases() throws SQLException {
        return purchaseDAO.getAll();
    }

    public Optional<Purchase> getPurchaseById(int purchaseID) throws SQLException {
        if (purchaseID <= 0) {
            return Optional.empty();
        }
        return purchaseDAO.getById(purchaseID);
    }

    public List<PurchaseItem> getItemsByPurchaseId(int purchaseID) throws SQLException {
        if (purchaseID <= 0) {
            return List.of();
        }
        return purchaseItemDAO.getByPurchaseId(purchaseID);
    }

    /**
     * Atomically records a purchase header, its line items, and updates
     * medicine stock on a single shared database connection.
     * Rollback is performed if any operation fails.
     */
    public boolean recordPurchase(Purchase purchase, List<PurchaseItem> items) throws SQLException {
        validatePurchase(purchase, items);

        String insertPurchaseSql = """
                INSERT INTO Purchases
                    (SupplierID, UserID, PurchaseDate, TotalAmount, PaymentMethod)
                VALUES (?, ?, ?, ?, ?)
                """;

        String insertItemSql = """
                INSERT INTO Purchase_Items
                    (PurchaseID, MedicineID, Quantity, PurchasePrice, Subtotal)
                VALUES (?, ?, ?, ?, ?)
                """;

        String updateStockSql = """
                UPDATE Medicines
                SET Quantity = Quantity + ?
                WHERE MedicineID = ?
                """;

        Connection conn = null;
        try {
            conn = DBconnection.getConnection();
            conn.setAutoCommit(false);

            // 1. Insert Purchase Header
            int purchaseId;
            try (PreparedStatement stmt = conn.prepareStatement(insertPurchaseSql, Statement.RETURN_GENERATED_KEYS)) {
                stmt.setInt(1, purchase.getSupplierID());
                stmt.setInt(2, purchase.getUserID());
                stmt.setDate(3, purchase.getPurchaseDate());
                stmt.setBigDecimal(4, purchase.getTotalAmount());
                stmt.setString(5, purchase.getPaymentMethod().trim());

                int affected = stmt.executeUpdate();
                if (affected != 1) {
                    throw new SQLException("Failed to insert purchase header.");
                }

                try (ResultSet rs = stmt.getGeneratedKeys()) {
                    if (!rs.next()) {
                        throw new SQLException("Purchase header was inserted, but no ID was generated.");
                    }
                    purchaseId = rs.getInt(1);
                    purchase.setPurchaseID(purchaseId);
                }
            }

            // 2. Insert Line Items
            try (PreparedStatement itemStmt = conn.prepareStatement(insertItemSql, Statement.RETURN_GENERATED_KEYS)) {
                for (PurchaseItem item : items) {
                    item.setPurchaseID(purchaseId);
                    itemStmt.setInt(1, purchaseId);
                    itemStmt.setInt(2, item.getMedicineID());
                    itemStmt.setInt(3, item.getQuantity());
                    itemStmt.setBigDecimal(4, item.getPurchasePrice());
                    itemStmt.setBigDecimal(5, item.getSubtotal());

                    int affected = itemStmt.executeUpdate();
                    if (affected != 1) {
                        throw new SQLException("Failed to insert purchase item for medicine ID: " + item.getMedicineID());
                    }

                    try (ResultSet rs = itemStmt.getGeneratedKeys()) {
                        if (rs.next()) {
                            item.setPurchaseItemID(rs.getInt(1));
                        }
                    }
                }
            }

            // 3. Atomically Increment Medicine Stock
            try (PreparedStatement stockStmt = conn.prepareStatement(updateStockSql)) {
                for (PurchaseItem item : items) {
                    stockStmt.setInt(1, item.getQuantity());
                    stockStmt.setInt(2, item.getMedicineID());
                    int rows = stockStmt.executeUpdate();
                    if (rows != 1) {
                        throw new SQLException("Medicine with ID " + item.getMedicineID() + " does not exist for stock update.");
                    }
                }
            }

            // 4. Commit transaction
            conn.commit();
            return true;

        } catch (SQLException ex) {
            if (conn != null) {
                try {
                    conn.rollback();
                } catch (SQLException rollbackEx) {
                    ex.addSuppressed(rollbackEx);
                }
            }
            throw ex;
        } finally {
            if (conn != null) {
                try {
                    conn.setAutoCommit(true);
                    conn.close();
                } catch (SQLException closeEx) {
                    // ignore close failure
                }
            }
        }
    }

    private void validatePurchase(Purchase purchase, List<PurchaseItem> items) {
        if (purchase == null) {
            throw new IllegalArgumentException("Purchase header cannot be null.");
        }
        if (purchase.getSupplierID() <= 0) {
            throw new IllegalArgumentException("Please select a valid supplier.");
        }
        if (purchase.getUserID() <= 0) {
            throw new IllegalArgumentException("Invalid user session recording the purchase.");
        }
        if (purchase.getPurchaseDate() == null) {
            throw new IllegalArgumentException("Purchase date is required.");
        }
        if (purchase.getPaymentMethod() == null || purchase.getPaymentMethod().isBlank()) {
            throw new IllegalArgumentException("Payment method is required.");
        }
        if (items == null || items.isEmpty()) {
            throw new IllegalArgumentException("Purchase must contain at least one line item.");
        }

        BigDecimal calculatedTotal = BigDecimal.ZERO;
        for (PurchaseItem item : items) {
            if (item.getMedicineID() <= 0) {
                throw new IllegalArgumentException("Invalid medicine in purchase item.");
            }
            if (item.getQuantity() <= 0) {
                throw new IllegalArgumentException("Item quantity must be greater than zero.");
            }
            if (item.getPurchasePrice() == null || item.getPurchasePrice().signum() < 0) {
                throw new IllegalArgumentException("Purchase price cannot be negative.");
            }
            BigDecimal expectedSubtotal = item.getPurchasePrice()
                    .multiply(BigDecimal.valueOf(item.getQuantity()))
                    .setScale(2, RoundingMode.HALF_UP);
            item.setSubtotal(expectedSubtotal);
            calculatedTotal = calculatedTotal.add(expectedSubtotal);
        }

        purchase.setTotalAmount(calculatedTotal);
    }
}
