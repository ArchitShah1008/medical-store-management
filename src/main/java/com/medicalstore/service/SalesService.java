package com.medicalstore.service;

import com.medicalstore.configuration.DBconnection;
import com.medicalstore.dao.SaleDAO;
import com.medicalstore.dao.SaleItemDAO;
import com.medicalstore.dao.impl.SaleDAOImpl;
import com.medicalstore.dao.impl.SaleItemDAOImpl;
import com.medicalstore.model.Sale;
import com.medicalstore.model.SaleItem;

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
 * Service managing point-of-sale transactions with atomic rollback and
 * concurrency-safe inventory deductions.
 */
public class SalesService {

    private final SaleDAO saleDAO;
    private final SaleItemDAO saleItemDAO;

    public SalesService() {
        this(new SaleDAOImpl(), new SaleItemDAOImpl());
    }

    public SalesService(SaleDAO saleDAO, SaleItemDAO saleItemDAO) {
        this.saleDAO = saleDAO;
        this.saleItemDAO = saleItemDAO;
    }

    public List<Sale> getAllSales() throws SQLException {
        return saleDAO.getAll();
    }

    public Optional<Sale> getSaleById(int saleID) throws SQLException {
        if (saleID <= 0) {
            return Optional.empty();
        }
        return saleDAO.getById(saleID);
    }

    public List<SaleItem> getItemsBySaleId(int saleID) throws SQLException {
        if (saleID <= 0) {
            return List.of();
        }
        return saleItemDAO.getBySaleId(saleID);
    }

    /**
     * Records a sale header, sale items, and atomic stock deductions in a single transaction.
     * Prevents negative stock and concurrency overselling via conditional UPDATE.
     */
    public boolean recordSale(Sale sale, List<SaleItem> items) throws SQLException {
        validateSale(sale, items);

        String insertSaleSql = """
                INSERT INTO Sales
                    (CustomerID, UserID, SaleDate, Discount, TotalAmount)
                VALUES (?, ?, ?, ?, ?)
                """;

        String insertItemSql = """
                INSERT INTO Sale_Items
                    (SaleID, MedicineID, Quantity, SellingPrice, Subtotal)
                VALUES (?, ?, ?, ?, ?)
                """;

        // Concurrency-safe atomic deduction: fails if available quantity is less than requested
        String deductStockSql = """
                UPDATE Medicines
                SET Quantity = Quantity - ?
                WHERE MedicineID = ? AND Quantity >= ?
                """;

        Connection conn = null;
        try {
            conn = DBconnection.getConnection();
            conn.setAutoCommit(false);

            // 1. Deduct Stock First With Concurrency Protection
            try (PreparedStatement stockStmt = conn.prepareStatement(deductStockSql)) {
                for (SaleItem item : items) {
                    stockStmt.setInt(1, item.getQuantity());
                    stockStmt.setInt(2, item.getMedicineID());
                    stockStmt.setInt(3, item.getQuantity());

                    int rows = stockStmt.executeUpdate();
                    if (rows != 1) {
                        throw new SQLException("Insufficient stock or medicine unavailable for medicine ID: "
                                + item.getMedicineID() + ". The sale has been aborted.");
                    }
                }
            }

            // 2. Insert Sale Header
            int saleId;
            try (PreparedStatement stmt = conn.prepareStatement(insertSaleSql, Statement.RETURN_GENERATED_KEYS)) {
                stmt.setInt(1, sale.getCustomerID());
                stmt.setInt(2, sale.getUserID());
                stmt.setDate(3, sale.getSaleDate());
                stmt.setBigDecimal(4, sale.getDiscount());
                stmt.setBigDecimal(5, sale.getTotalAmount());

                int affected = stmt.executeUpdate();
                if (affected != 1) {
                    throw new SQLException("Failed to insert sale header.");
                }

                try (ResultSet rs = stmt.getGeneratedKeys()) {
                    if (!rs.next()) {
                        throw new SQLException("Sale was inserted, but no ID was generated.");
                    }
                    saleId = rs.getInt(1);
                    sale.setSaleID(saleId);
                }
            }

            // 3. Insert Line Items
            try (PreparedStatement itemStmt = conn.prepareStatement(insertItemSql, Statement.RETURN_GENERATED_KEYS)) {
                for (SaleItem item : items) {
                    item.setSaleID(saleId);
                    itemStmt.setInt(1, saleId);
                    itemStmt.setInt(2, item.getMedicineID());
                    itemStmt.setInt(3, item.getQuantity());
                    itemStmt.setBigDecimal(4, item.getSellingPrice());
                    itemStmt.setBigDecimal(5, item.getSubtotal());

                    int affected = itemStmt.executeUpdate();
                    if (affected != 1) {
                        throw new SQLException("Failed to insert sale item for medicine ID: " + item.getMedicineID());
                    }

                    try (ResultSet rs = itemStmt.getGeneratedKeys()) {
                        if (rs.next()) {
                            item.setSaleItemID(rs.getInt(1));
                        }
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
                    // ignore
                }
            }
        }
    }

    private void validateSale(Sale sale, List<SaleItem> items) {
        if (sale == null) {
            throw new IllegalArgumentException("Sale header cannot be null.");
        }
        if (sale.getCustomerID() <= 0) {
            throw new IllegalArgumentException("Please select a valid customer.");
        }
        if (sale.getUserID() <= 0) {
            throw new IllegalArgumentException("Invalid user session recording the sale.");
        }
        if (sale.getSaleDate() == null) {
            throw new IllegalArgumentException("Sale date is required.");
        }
        if (items == null || items.isEmpty()) {
            throw new IllegalArgumentException("Sale cart must contain at least one medicine item.");
        }

        BigDecimal subtotalSum = BigDecimal.ZERO;
        for (SaleItem item : items) {
            if (item.getMedicineID() <= 0) {
                throw new IllegalArgumentException("Invalid medicine in sale item.");
            }
            if (item.getQuantity() <= 0) {
                throw new IllegalArgumentException("Sale quantity must be greater than zero.");
            }
            if (item.getSellingPrice() == null || item.getSellingPrice().signum() < 0) {
                throw new IllegalArgumentException("Selling price cannot be negative.");
            }
            BigDecimal expectedSubtotal = item.getSellingPrice()
                    .multiply(BigDecimal.valueOf(item.getQuantity()))
                    .setScale(2, RoundingMode.HALF_UP);
            item.setSubtotal(expectedSubtotal);
            subtotalSum = subtotalSum.add(expectedSubtotal);
        }

        BigDecimal discount = sale.getDiscount();
        if (discount == null) {
            discount = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
            sale.setDiscount(discount);
        }

        if (discount.signum() < 0) {
            throw new IllegalArgumentException("Discount cannot be negative.");
        }

        if (discount.compareTo(subtotalSum) > 0) {
            throw new IllegalArgumentException("Discount cannot exceed the sale subtotal ($" + subtotalSum + ").");
        }

        BigDecimal netTotal = subtotalSum.subtract(discount).setScale(2, RoundingMode.HALF_UP);
        sale.setTotalAmount(netTotal);
    }
}
