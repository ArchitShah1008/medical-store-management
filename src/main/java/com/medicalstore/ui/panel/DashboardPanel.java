package com.medicalstore.ui.panel;

import com.medicalstore.model.Purchase;
import com.medicalstore.model.Sale;
import com.medicalstore.service.DashboardService;
import com.medicalstore.service.DashboardService.DashboardMetrics;
import com.medicalstore.util.FormatUtils;
import com.medicalstore.util.UITheme;

import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.function.BiConsumer;

/**
 * Admin Dashboard panel displaying executive KPIs, architecture management modules,
 * and cross-department transaction audits.
 */
public class DashboardPanel extends JPanel {

    private final DashboardService dashboardService;
    private final BiConsumer<String, String> navigator;

    // Metric display labels
    private JLabel totalMedicinesLabel;
    private JLabel lowStockLabel;
    private JLabel totalSuppliersLabel;
    private JLabel totalCustomersLabel;
    private JLabel totalSalesLabel;
    private JLabel totalPurchasesLabel;

    // Recent transaction tables
    private JTable recentSalesTable;
    private DefaultTableModel salesTableModel;
    private JTable recentPurchasesTable;
    private DefaultTableModel purchasesTableModel;

    private JButton refreshButton;
    private JLabel statusLabel;

    public DashboardPanel() {
        this(null, new DashboardService());
    }

    public DashboardPanel(BiConsumer<String, String> navigator) {
        this(navigator, new DashboardService());
    }

    public DashboardPanel(BiConsumer<String, String> navigator, DashboardService dashboardService) {
        this.navigator = navigator;
        this.dashboardService = dashboardService;
        initUI();
        refreshData();
    }

    private void initUI() {
        setLayout(new BorderLayout());
        setBackground(UITheme.BG_LIGHT);

        JPanel scrollableContainer = new JPanel();
        scrollableContainer.setLayout(new BoxLayout(scrollableContainer, BoxLayout.Y_AXIS));
        scrollableContainer.setBackground(UITheme.BG_LIGHT);
        scrollableContainer.setBorder(new EmptyBorder(20, 24, 24, 24));

        // 1. Top Header
        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setOpaque(false);
        headerPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 60));

        JPanel titleBlock = new JPanel(new GridLayout(2, 1, 0, 4));
        titleBlock.setOpaque(false);
        JLabel pageTitle = new JLabel("Admin Dashboard");
        pageTitle.setFont(UITheme.FONT_TITLE);
        pageTitle.setForeground(UITheme.PRIMARY_DARK);

        statusLabel = new JLabel("System Administration • Executive Operations & Full Financial Auditing");
        statusLabel.setFont(UITheme.FONT_REGULAR);
        statusLabel.setForeground(UITheme.TEXT_MUTED);

        titleBlock.add(pageTitle);
        titleBlock.add(statusLabel);

        refreshButton = UITheme.createSecondaryButton("Refresh Data");
        refreshButton.addActionListener(e -> refreshData());

        headerPanel.add(titleBlock, BorderLayout.WEST);
        headerPanel.add(refreshButton, BorderLayout.EAST);
        scrollableContainer.add(headerPanel);
        scrollableContainer.add(Box.createVerticalStrut(18));

        // 2. Executive KPI Overview Cards (2 rows x 3 columns)
        JPanel cardsGrid = new JPanel(new GridLayout(2, 3, 16, 16));
        cardsGrid.setOpaque(false);
        cardsGrid.setMaximumSize(new Dimension(Integer.MAX_VALUE, 220));

        totalMedicinesLabel = new JLabel("0");
        lowStockLabel = new JLabel("0");
        totalSuppliersLabel = new JLabel("0");
        totalCustomersLabel = new JLabel("0");
        totalSalesLabel = new JLabel("$0.00");
        totalPurchasesLabel = new JLabel("$0.00");

        cardsGrid.add(createKpiCard("Total Medicines (Formulary)", totalMedicinesLabel, UITheme.PRIMARY));
        cardsGrid.add(createKpiCard("Low / Out of Stock Alerts", lowStockLabel, UITheme.DANGER));
        cardsGrid.add(createKpiCard("Total Suppliers (Vendors)", totalSuppliersLabel, UITheme.SECONDARY));
        cardsGrid.add(createKpiCard("Total Customers (Profiles)", totalCustomersLabel, UITheme.SECONDARY));
        cardsGrid.add(createKpiCard("Total Sales Revenue", totalSalesLabel, UITheme.SUCCESS));
        cardsGrid.add(createKpiCard("Total Inward Purchases", totalPurchasesLabel, UITheme.WARNING));

        scrollableContainer.add(cardsGrid);
        scrollableContainer.add(Box.createVerticalStrut(24));

        // 3. ARCHITECTURE ADMIN MODULES (6 Cards matching diagram)
        JLabel modulesHeader = new JLabel("Administrative Management Modules (System Architecture)");
        modulesHeader.setFont(UITheme.FONT_HEADER);
        modulesHeader.setForeground(UITheme.TEXT_PRIMARY);
        modulesHeader.setAlignmentX(Component.LEFT_ALIGNMENT);
        scrollableContainer.add(modulesHeader);
        scrollableContainer.add(Box.createVerticalStrut(12));

        JPanel adminModulesGrid = new JPanel(new GridLayout(2, 3, 16, 16));
        adminModulesGrid.setOpaque(false);
        adminModulesGrid.setMaximumSize(new Dimension(Integer.MAX_VALUE, 290));

        // Box 1: Medicine Management
        adminModulesGrid.add(createModuleCard(
                "Medicine Management",
                "Maintain medicine catalog details, batch expiry dates, selling prices, and stock quantities.",
                "Manage Medicines",
                UITheme.PRIMARY,
                () -> navigateTo("MEDICINES", "Medicine Management")
        ));

        // Box 2: Supplier Management
        adminModulesGrid.add(createModuleCard(
                "Supplier Management",
                "Maintain pharmaceutical supplier contact information, vendor addresses, and contract details.",
                "Manage Suppliers",
                UITheme.SECONDARY,
                () -> navigateTo("SUPPLIERS", "Supplier Management")
        ));

        // Box 3: Customer Management
        adminModulesGrid.add(createModuleCard(
                "Customer Management",
                "Maintain registered customer profiles, contact numbers, and prescription transaction history.",
                "Manage Customers",
                UITheme.SECONDARY,
                () -> navigateTo("CUSTOMERS", "Customer Management")
        ));

        // Box 4: User Management
        adminModulesGrid.add(createModuleCard(
                "User Management",
                "Manage employee system users, assign role authorizations (Admin/Pharmacist), and credential security.",
                "Manage Users",
                UITheme.PRIMARY_DARK,
                () -> navigateTo("USERS", "User Management")
        ));

        // Box 5: Purchase Management
        adminModulesGrid.add(createModuleCard(
                "Purchase Management",
                "Record inward supplier procurement orders, purchase line items, and automate stock replenishment.",
                "Manage Purchases",
                UITheme.WARNING,
                () -> navigateTo("PURCHASES", "Purchase Management")
        ));

        // Box 6: Sales & Reports
        adminModulesGrid.add(createModuleCard(
                "Sales & Reports",
                "Execute point of sale billing, monitor gross revenues, discounts, and print sales audit reports.",
                "Sales & Financials",
                UITheme.SUCCESS,
                () -> navigateTo("SALES", "Sales & Reports")
        ));

        scrollableContainer.add(adminModulesGrid);
        scrollableContainer.add(Box.createVerticalStrut(24));

        // 4. Recent Transactions Section (Sales & Purchases side by side)
        JPanel tablesPanel = new JPanel(new GridLayout(1, 2, 16, 0));
        tablesPanel.setOpaque(false);
        tablesPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 300));

        // Recent Sales Table Card
        JPanel salesCard = UITheme.createCardPanel();
        salesCard.setLayout(new BorderLayout(0, 10));
        JLabel salesCardTitle = new JLabel("Recent Customer Sales");
        salesCardTitle.setFont(UITheme.FONT_HEADER);
        salesCardTitle.setForeground(UITheme.PRIMARY_DARK);
        salesCard.add(salesCardTitle, BorderLayout.NORTH);

        String[] salesCols = {"Sale ID", "Customer ID", "Date", "Discount", "Total Amount"};
        salesTableModel = new DefaultTableModel(salesCols, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        recentSalesTable = new JTable(salesTableModel);
        UITheme.styleTable(recentSalesTable);
        JScrollPane salesScroll = new JScrollPane(recentSalesTable);
        salesScroll.setPreferredSize(new Dimension(0, 180));
        salesCard.add(salesScroll, BorderLayout.CENTER);

        // Recent Purchases Table Card
        JPanel purchasesCard = UITheme.createCardPanel();
        purchasesCard.setLayout(new BorderLayout(0, 10));
        JLabel purchasesCardTitle = new JLabel("Recent Supplier Purchases");
        purchasesCardTitle.setFont(UITheme.FONT_HEADER);
        purchasesCardTitle.setForeground(UITheme.PRIMARY_DARK);
        purchasesCard.add(purchasesCardTitle, BorderLayout.NORTH);

        String[] purchaseCols = {"Purchase ID", "Supplier ID", "Date", "Total Cost"};
        purchasesTableModel = new DefaultTableModel(purchaseCols, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        recentPurchasesTable = new JTable(purchasesTableModel);
        UITheme.styleTable(recentPurchasesTable);
        JScrollPane purchaseScroll = new JScrollPane(recentPurchasesTable);
        purchaseScroll.setPreferredSize(new Dimension(0, 180));
        purchasesCard.add(purchaseScroll, BorderLayout.CENTER);

        tablesPanel.add(salesCard);
        tablesPanel.add(purchasesCard);

        scrollableContainer.add(tablesPanel);

        JScrollPane outerScroll = new JScrollPane(scrollableContainer);
        outerScroll.setBorder(BorderFactory.createEmptyBorder());
        outerScroll.getVerticalScrollBar().setUnitIncrement(16);
        add(outerScroll, BorderLayout.CENTER);
    }

    private void navigateTo(String cardName, String title) {
        if (navigator != null) {
            navigator.accept(cardName, title);
        }
    }

    private JPanel createKpiCard(String title, JLabel valueLabel, Color accentColor) {
        JPanel card = UITheme.createCardPanel();
        card.setLayout(new BorderLayout(0, 8));
        card.setBorder(new CompoundBorder(
                BorderFactory.createMatteBorder(0, 4, 0, 0, accentColor),
                new EmptyBorder(14, 18, 14, 18)
        ));

        JLabel titleLbl = new JLabel(title);
        titleLbl.setFont(UITheme.FONT_SUBHEADER);
        titleLbl.setForeground(UITheme.TEXT_MUTED);

        valueLabel.setFont(UITheme.FONT_METRIC);
        valueLabel.setForeground(accentColor);

        card.add(titleLbl, BorderLayout.NORTH);
        card.add(valueLabel, BorderLayout.CENTER);
        return card;
    }

    private JPanel createModuleCard(String title, String description, String buttonText,
                                    Color accentColor, Runnable action) {
        JPanel card = UITheme.createCardPanel();
        card.setLayout(new BorderLayout(0, 8));
        card.setBorder(new CompoundBorder(
                new LineBorder(new Color(229, 231, 235), 1, true),
                new EmptyBorder(14, 16, 14, 16)
        ));

        JLabel titleLbl = new JLabel(title);
        titleLbl.setFont(UITheme.FONT_HEADER);
        titleLbl.setForeground(UITheme.PRIMARY_DARK);

        JTextArea descArea = new JTextArea(description);
        descArea.setFont(UITheme.FONT_REGULAR);
        descArea.setForeground(UITheme.TEXT_MUTED);
        descArea.setWrapStyleWord(true);
        descArea.setLineWrap(true);
        descArea.setEditable(false);
        descArea.setOpaque(false);
        descArea.setFocusable(false);

        JButton actionBtn = UITheme.createPrimaryButton(buttonText);
        actionBtn.addActionListener(e -> {
            if (action != null) action.run();
        });

        card.add(titleLbl, BorderLayout.NORTH);
        card.add(descArea, BorderLayout.CENTER);
        card.add(actionBtn, BorderLayout.SOUTH);

        return card;
    }

    public void refreshData() {
        statusLabel.setText("Updating executive metrics from database...");

        SwingWorker<DashboardMetrics, Void> worker = new SwingWorker<>() {
            @Override
            protected DashboardMetrics doInBackground() throws Exception {
                return dashboardService.loadMetrics();
            }

            @Override
            protected void done() {
                try {
                    DashboardMetrics metrics = get();

                    totalMedicinesLabel.setText(String.valueOf(metrics.totalMedicines));
                    lowStockLabel.setText(String.valueOf(metrics.lowStockCount));
                    totalSuppliersLabel.setText(String.valueOf(metrics.totalSuppliers));
                    totalCustomersLabel.setText(String.valueOf(metrics.totalCustomers));
                    totalSalesLabel.setText(FormatUtils.formatCurrency(metrics.totalSalesAmount));
                    totalPurchasesLabel.setText(FormatUtils.formatCurrency(metrics.totalPurchasesAmount));

                    // Populate recent sales
                    salesTableModel.setRowCount(0);
                    for (Sale s : metrics.recentSales) {
                        salesTableModel.addRow(new Object[]{
                                s.getSaleID(),
                                s.getCustomerID() > 0 ? "Customer #" + s.getCustomerID() : "Walk-in",
                                s.getSaleDate() != null ? s.getSaleDate().toString() : "N/A",
                                FormatUtils.formatCurrency(s.getDiscount()),
                                FormatUtils.formatCurrency(s.getTotalAmount())
                        });
                    }

                    // Populate recent purchases
                    purchasesTableModel.setRowCount(0);
                    for (Purchase p : metrics.recentPurchases) {
                        purchasesTableModel.addRow(new Object[]{
                                p.getPurchaseID(),
                                p.getSupplierID(),
                                p.getPurchaseDate() != null ? p.getPurchaseDate().toString() : "N/A",
                                FormatUtils.formatCurrency(p.getTotalAmount())
                        });
                    }

                    statusLabel.setText("Dashboard synchronized with database • All metrics up to date");
                } catch (Exception ex) {
                    statusLabel.setText("Error loading metrics: " + ex.getMessage());
                }
            }
        };
        worker.execute();
    }
}
