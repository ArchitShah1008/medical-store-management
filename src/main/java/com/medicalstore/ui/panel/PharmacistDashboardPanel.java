package com.medicalstore.ui.panel;

import com.medicalstore.model.Customer;
import com.medicalstore.model.Medicine;
import com.medicalstore.model.Sale;
import com.medicalstore.service.*;
import com.medicalstore.ui.dialog.ReceiptDialog;
import com.medicalstore.util.FormatUtils;
import com.medicalstore.util.UITheme;

import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.sql.Date;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.BiConsumer;

/**
 * Dedicated dashboard for Pharmacists and Sales Clerks, strictly matching
 * the presentation layer architecture diagram for pharmacy operations.
 */
public class PharmacistDashboardPanel extends JPanel {

    private final DashboardService dashboardService;
    private final SalesService salesService;
    private final MedicineService medicineService;
    private final CustomerService customerService;
    private final AuthenticationService authService;
    private final BiConsumer<String, String> navigator;

    // Metric display labels
    private JLabel totalMedicinesLabel;
    private JLabel lowStockLabel;
    private JLabel expiringSoonLabel;
    private JLabel totalCustomersLabel;
    private JLabel totalSalesCountLabel;

    // Recent Dispensed Sales Table
    private JTable recentSalesTable;
    private DefaultTableModel salesTableModel;
    private final List<Sale> recentSalesList = new ArrayList<>();

    private JLabel statusLabel;
    private JTextField quickSearchField;

    public PharmacistDashboardPanel(BiConsumer<String, String> navigator) {
        this(navigator, new DashboardService(), new SalesService(),
                new MedicineService(), new CustomerService(), AuthenticationService.getInstance());
    }

    public PharmacistDashboardPanel(BiConsumer<String, String> navigator,
                                    DashboardService dashboardService, SalesService salesService,
                                    MedicineService medicineService, CustomerService customerService,
                                    AuthenticationService authService) {
        this.navigator = navigator;
        this.dashboardService = dashboardService;
        this.salesService = salesService;
        this.medicineService = medicineService;
        this.customerService = customerService;
        this.authService = authService;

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

        // 1. TOP HEADER
        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setOpaque(false);
        headerPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 60));

        JPanel titleBlock = new JPanel(new GridLayout(2, 1, 0, 4));
        titleBlock.setOpaque(false);

        JLabel pageTitle = new JLabel("Pharmacist / Sales Clerk Dashboard");
        pageTitle.setFont(UITheme.FONT_TITLE);
        pageTitle.setForeground(UITheme.PRIMARY_DARK);

        statusLabel = new JLabel("Pharmacy Dispensing • Stock & Expiry Verification • Point of Sale (POS) Billing");
        statusLabel.setFont(UITheme.FONT_REGULAR);
        statusLabel.setForeground(UITheme.TEXT_MUTED);

        titleBlock.add(pageTitle);
        titleBlock.add(statusLabel);

        JButton refreshButton = UITheme.createSecondaryButton("Refresh Data");
        refreshButton.addActionListener(e -> refreshData());

        headerPanel.add(titleBlock, BorderLayout.WEST);
        headerPanel.add(refreshButton, BorderLayout.EAST);
        scrollableContainer.add(headerPanel);
        scrollableContainer.add(Box.createVerticalStrut(18));

        // 2. PHARMACY OPERATIONAL COUNTERS (5 KPI Cards)
        JPanel countersGrid = new JPanel(new GridLayout(1, 5, 14, 0));
        countersGrid.setOpaque(false);
        countersGrid.setMaximumSize(new Dimension(Integer.MAX_VALUE, 100));

        totalMedicinesLabel = new JLabel("0");
        lowStockLabel = new JLabel("0");
        expiringSoonLabel = new JLabel("0");
        totalCustomersLabel = new JLabel("0");
        totalSalesCountLabel = new JLabel("0");

        countersGrid.add(createMiniCard("Total Formulary", totalMedicinesLabel, UITheme.PRIMARY, "Active Medicines"));
        countersGrid.add(createMiniCard("Low Stock (<10)", lowStockLabel, UITheme.DANGER, "Requires Refill"));
        countersGrid.add(createMiniCard("Expiring Soon", expiringSoonLabel, UITheme.WARNING, "Within 90 Days"));
        countersGrid.add(createMiniCard("Customers", totalCustomersLabel, UITheme.SECONDARY, "Registered Profiles"));
        countersGrid.add(createMiniCard("Bills Dispensed", totalSalesCountLabel, UITheme.ACCENT_GREEN, "Completed Sales"));

        scrollableContainer.add(countersGrid);
        scrollableContainer.add(Box.createVerticalStrut(22));

        // 3. ARCHITECTURE ACTIONS (6 Dedicated Cards matching diagram)
        JLabel modulesHeader = new JLabel("Pharmacy Operations (Architecture Workflow)");
        modulesHeader.setFont(UITheme.FONT_HEADER);
        modulesHeader.setForeground(UITheme.TEXT_PRIMARY);
        modulesHeader.setAlignmentX(Component.LEFT_ALIGNMENT);
        scrollableContainer.add(modulesHeader);
        scrollableContainer.add(Box.createVerticalStrut(10));

        JPanel actionCardsGrid = new JPanel(new GridLayout(2, 3, 16, 16));
        actionCardsGrid.setOpaque(false);
        actionCardsGrid.setMaximumSize(new Dimension(Integer.MAX_VALUE, 300));

        // Box 1: Search Medicines
        actionCardsGrid.add(createActionCard(
                "Search Medicines",
                "Instant lookup across medicine names, formulas, dosages, and rack locations.",
                "Search Formulary",
                UITheme.PRIMARY,
                () -> {
                    if (navigator != null) navigator.accept("MEDICINES", "Search Medicines");
                }
        ));

        // Box 2: Check Stock & Expiry
        actionCardsGrid.add(createActionCard(
                "Check Stock & Expiry",
                "Monitor real-time shelf stock quantities, low-stock warnings, and expiring batches.",
                "Inspect Stock & Expiry",
                UITheme.DANGER,
                () -> {
                    if (navigator != null) navigator.accept("MEDICINES", "Check Stock & Expiry");
                }
        ));

        // Box 3: Create Sale
        actionCardsGrid.add(createActionCard(
                "Create Sale",
                "Initiate retail customer sale, add medicine items, and calculate invoice totals.",
                "Create Sale (POS)",
                UITheme.ACCENT_GREEN,
                () -> {
                    if (navigator != null) navigator.accept("SALES", "Create Sale (POS)");
                }
        ));

        // Box 4: Customer Details
        actionCardsGrid.add(createActionCard(
                "Customer Details",
                "Access registered customer records, contact numbers, and prescription history.",
                "Customer Directory",
                UITheme.SECONDARY,
                () -> {
                    if (navigator != null) navigator.accept("CUSTOMERS", "Customer Details");
                }
        ));

        // Box 5: Process Payment
        actionCardsGrid.add(createActionCard(
                "Process Payment",
                "Cashier register workflow: apply discounts, compute taxes, and settle bills.",
                "Open POS Register",
                UITheme.PRIMARY_DARK,
                () -> {
                    if (navigator != null) navigator.accept("SALES", "Process Payment & Billing");
                }
        ));

        // Box 6: Print Receipt
        actionCardsGrid.add(createActionCard(
                "Print Receipt",
                "Generate official printable customer invoices, sales receipts, and duplicates.",
                "Print Latest Receipt",
                new Color(13, 148, 136),
                this::printLatestReceipt
        ));

        scrollableContainer.add(actionCardsGrid);
        scrollableContainer.add(Box.createVerticalStrut(24));

        // 4. RECENT DISPENSED SALES TABLE CARD
        JPanel salesCard = UITheme.createCardPanel();
        salesCard.setLayout(new BorderLayout(0, 10));
        salesCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, 320));

        JPanel tableHeader = new JPanel(new BorderLayout());
        tableHeader.setOpaque(false);

        JLabel tableTitle = new JLabel("Recent Dispensed Customer Sales");
        tableTitle.setFont(UITheme.FONT_HEADER);
        tableTitle.setForeground(UITheme.TEXT_PRIMARY);

        JButton printSelectedBtn = UITheme.createPrimaryButton("🖨️ View / Print Selected Receipt");
        printSelectedBtn.addActionListener(e -> printSelectedTableReceipt());

        tableHeader.add(tableTitle, BorderLayout.WEST);
        tableHeader.add(printSelectedBtn, BorderLayout.EAST);
        salesCard.add(tableHeader, BorderLayout.NORTH);

        String[] cols = {"Sale ID", "Customer ID", "Dispensed Date", "Discount", "Net Total Paid"};
        salesTableModel = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        recentSalesTable = new JTable(salesTableModel);
        UITheme.styleTable(recentSalesTable);

        JScrollPane tableScroll = new JScrollPane(recentSalesTable);
        tableScroll.setPreferredSize(new Dimension(0, 180));
        salesCard.add(tableScroll, BorderLayout.CENTER);

        scrollableContainer.add(salesCard);

        JScrollPane outerScrollPane = new JScrollPane(scrollableContainer);
        outerScrollPane.setBorder(BorderFactory.createEmptyBorder());
        outerScrollPane.getVerticalScrollBar().setUnitIncrement(16);
        add(outerScrollPane, BorderLayout.CENTER);
    }

    private JPanel createMiniCard(String title, JLabel valueLabel, Color accentColor, String subtitle) {
        JPanel card = UITheme.createCardPanel();
        card.setLayout(new BorderLayout(0, 4));
        card.setBorder(new CompoundBorder(
                BorderFactory.createMatteBorder(0, 4, 0, 0, accentColor),
                new EmptyBorder(10, 14, 10, 14)
        ));

        JLabel titleLbl = new JLabel(title);
        titleLbl.setFont(UITheme.FONT_SMALL);
        titleLbl.setForeground(UITheme.TEXT_MUTED);

        valueLabel.setFont(UITheme.FONT_METRIC);
        valueLabel.setForeground(accentColor);

        JLabel subLbl = new JLabel(subtitle);
        subLbl.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        subLbl.setForeground(UITheme.TEXT_MUTED);

        card.add(titleLbl, BorderLayout.NORTH);
        card.add(valueLabel, BorderLayout.CENTER);
        card.add(subLbl, BorderLayout.SOUTH);
        return card;
    }

    private JPanel createActionCard(String title, String description, String buttonText,
                                    Color accentColor, Runnable action) {
        JPanel card = UITheme.createCardPanel();
        card.setLayout(new BorderLayout(0, 10));
        card.setBorder(new CompoundBorder(
                new LineBorder(new Color(229, 231, 235), 1, true),
                new EmptyBorder(16, 18, 16, 18)
        ));

        // Top Title
        JLabel titleLbl = new JLabel(title);
        titleLbl.setFont(UITheme.FONT_HEADER);
        titleLbl.setForeground(UITheme.PRIMARY_DARK);

        // Center Description
        JTextArea descArea = new JTextArea(description);
        descArea.setFont(UITheme.FONT_REGULAR);
        descArea.setForeground(UITheme.TEXT_MUTED);
        descArea.setWrapStyleWord(true);
        descArea.setLineWrap(true);
        descArea.setEditable(false);
        descArea.setOpaque(false);
        descArea.setFocusable(false);

        // Action Button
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
        statusLabel.setText("Refreshing pharmacy operational data...");

        SwingWorker<Void, Void> worker = new SwingWorker<>() {
            private int medCount = 0;
            private int lowStock = 0;
            private int expiringSoon = 0;
            private int custCount = 0;
            private int salesCount = 0;
            private List<Sale> sales = new ArrayList<>();

            @Override
            protected Void doInBackground() throws Exception {
                // Medicines & Expiry check
                List<Medicine> meds = medicineService.getAllMedicines();
                medCount = meds.size();

                LocalDate thresholdDate = LocalDate.now().plusDays(90);
                Date sqlThreshold = Date.valueOf(thresholdDate);

                for (Medicine m : meds) {
                    if (m.getQuantity() <= 10) {
                        lowStock++;
                    }
                    if (m.getExpiryDate() != null && m.getExpiryDate().before(sqlThreshold)) {
                        expiringSoon++;
                    }
                }

                // Customers
                custCount = customerService.getAllCustomers().size();

                // Sales
                sales = salesService.getAllSales();
                salesCount = sales.size();

                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    totalMedicinesLabel.setText(String.valueOf(medCount));
                    lowStockLabel.setText(String.valueOf(lowStock));
                    expiringSoonLabel.setText(String.valueOf(expiringSoon));
                    totalCustomersLabel.setText(String.valueOf(custCount));
                    totalSalesCountLabel.setText(String.valueOf(salesCount));

                    recentSalesList.clear();
                    salesTableModel.setRowCount(0);

                    // Show up to 8 most recent sales
                    int start = Math.max(0, sales.size() - 8);
                    for (int i = sales.size() - 1; i >= start; i--) {
                        Sale s = sales.get(i);
                        recentSalesList.add(s);
                        salesTableModel.addRow(new Object[]{
                                "#" + s.getSaleID(),
                                s.getCustomerID() > 0 ? "Customer #" + s.getCustomerID() : "Walk-in",
                                s.getSaleDate() != null ? s.getSaleDate().toString() : "N/A",
                                FormatUtils.formatCurrency(s.getDiscount()),
                                FormatUtils.formatCurrency(s.getTotalAmount())
                        });
                    }

                    statusLabel.setText("Pharmacy operations online • Formularies & stock verified");
                } catch (Exception ex) {
                    statusLabel.setText("Error updating metrics: " + ex.getMessage());
                }
            }
        };
        worker.execute();
    }

    private void printLatestReceipt() {
        if (recentSalesList.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "No completed sales found in history to print.",
                    "No Sales Available", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        Sale latestSale = recentSalesList.get(0);
        ReceiptDialog dlg = new ReceiptDialog(
                SwingUtilities.getWindowAncestor(this),
                latestSale, salesService, medicineService, customerService,
                authService.getCurrentUser() != null ? authService.getCurrentUser().getFullName() : "Pharmacist"
        );
        dlg.setVisible(true);
    }

    private void printSelectedTableReceipt() {
        int viewRow = recentSalesTable.getSelectedRow();
        if (viewRow == -1) {
            JOptionPane.showMessageDialog(this,
                    "Please select a dispensed sale from the table above to print.",
                    "No Sale Selected", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int modelRow = recentSalesTable.convertRowIndexToModel(viewRow);
        Sale selectedSale = recentSalesList.get(modelRow);
        ReceiptDialog dlg = new ReceiptDialog(
                SwingUtilities.getWindowAncestor(this),
                selectedSale, salesService, medicineService, customerService,
                authService.getCurrentUser() != null ? authService.getCurrentUser().getFullName() : "Pharmacist"
        );
        dlg.setVisible(true);
    }
}
