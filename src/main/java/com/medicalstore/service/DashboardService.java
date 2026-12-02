package com.medicalstore.service;

import com.medicalstore.dao.*;
import com.medicalstore.dao.impl.*;
import com.medicalstore.model.Medicine;
import com.medicalstore.model.Purchase;
import com.medicalstore.model.Sale;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;

/**
 * Service aggregating genuine operational metrics for the executive dashboard.
 */
public class DashboardService {

    private final MedicineDAO medicineDAO;
    private final SupplierDAO supplierDAO;
    private final CustomerDAO customerDAO;
    private final PurchaseDAO purchaseDAO;
    private final SaleDAO saleDAO;

    public static class DashboardMetrics {
        public int totalMedicines;
        public int lowStockCount;
        public int outOfStockCount;
        public int totalSuppliers;
        public int totalCustomers;
        public int totalPurchasesCount;
        public BigDecimal totalPurchasesAmount = BigDecimal.ZERO;
        public int totalSalesCount;
        public BigDecimal totalSalesAmount = BigDecimal.ZERO;
        public List<Sale> recentSales = List.of();
        public List<Purchase> recentPurchases = List.of();
    }

    public DashboardService() {
        this(new MedicineDAOImpl(), new SupplierDAOImpl(), new CustomerDAOImpl(), new PurchaseDAOImpl(), new SaleDAOImpl());
    }

    public DashboardService(MedicineDAO medicineDAO, SupplierDAO supplierDAO,
                            CustomerDAO customerDAO, PurchaseDAO purchaseDAO, SaleDAO saleDAO) {
        this.medicineDAO = medicineDAO;
        this.supplierDAO = supplierDAO;
        this.customerDAO = customerDAO;
        this.purchaseDAO = purchaseDAO;
        this.saleDAO = saleDAO;
    }

    public DashboardMetrics loadMetrics() throws SQLException {
        DashboardMetrics metrics = new DashboardMetrics();

        // 1. Medicines & Stock
        List<Medicine> medicines = medicineDAO.getAll();
        metrics.totalMedicines = medicines.size();
        for (Medicine m : medicines) {
            if (m.getQuantity() == 0) {
                metrics.outOfStockCount++;
            } else if (m.getQuantity() <= 10) {
                metrics.lowStockCount++;
            }
        }

        // 2. Suppliers & Customers
        metrics.totalSuppliers = supplierDAO.getAll().size();
        metrics.totalCustomers = customerDAO.getAll().size();

        // 3. Purchases
        List<Purchase> purchases = purchaseDAO.getAll();
        metrics.totalPurchasesCount = purchases.size();
        for (Purchase p : purchases) {
            if (p.getTotalAmount() != null) {
                metrics.totalPurchasesAmount = metrics.totalPurchasesAmount.add(p.getTotalAmount());
            }
        }
        if (!purchases.isEmpty()) {
            int fromIndex = Math.max(0, purchases.size() - 5);
            metrics.recentPurchases = purchases.subList(fromIndex, purchases.size());
        }

        // 4. Sales
        List<Sale> sales = saleDAO.getAll();
        metrics.totalSalesCount = sales.size();
        for (Sale s : sales) {
            if (s.getTotalAmount() != null) {
                metrics.totalSalesAmount = metrics.totalSalesAmount.add(s.getTotalAmount());
            }
        }
        if (!sales.isEmpty()) {
            int fromIndex = Math.max(0, sales.size() - 5);
            metrics.recentSales = sales.subList(fromIndex, sales.size());
        }

        return metrics;
    }
}
