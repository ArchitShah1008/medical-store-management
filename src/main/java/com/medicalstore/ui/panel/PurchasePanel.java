package com.medicalstore.ui.panel;

import com.medicalstore.model.Medicine;
import com.medicalstore.model.Purchase;
import com.medicalstore.model.PurchaseItem;
import com.medicalstore.model.Supplier;
import com.medicalstore.model.User;
import com.medicalstore.service.AuthenticationService;
import com.medicalstore.service.MedicineService;
import com.medicalstore.service.PurchaseService;
import com.medicalstore.service.SupplierService;
import com.medicalstore.util.FormatUtils;
import com.medicalstore.util.UITheme;
import com.medicalstore.util.ValidationUtils;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Date;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Screen for managing multi-item supplier purchases and viewing historical purchase invoices.
 */
public class PurchasePanel extends JPanel {

    private final PurchaseService purchaseService;
    private final SupplierService supplierService;
    private final MedicineService medicineService;
    private final AuthenticationService authService;

    // Line items for the invoice being created
    private final List<PurchaseItem> invoiceItems = new ArrayList<>();
    private final List<String> invoiceMedicineNames = new ArrayList<>();

    // Cached lookups
    private final List<Supplier> suppliers = new ArrayList<>();
    private final List<Medicine> medicines = new ArrayList<>();
    private final List<Purchase> purchaseHistoryList = new ArrayList<>();

    // Form inputs
    private JComboBox<Supplier> supplierCombo;
    private JTextField dateField;
    private JComboBox<String> paymentMethodCombo;
    private JComboBox<Medicine> medicineCombo;
    private JTextField itemQtyField;
    private JTextField itemPriceField;
    private JLabel totalAmountLabel;

    // Tables
    private JTable invoiceItemsTable;
    private DefaultTableModel invoiceItemsModel;

    private JTable historyTable;
    private DefaultTableModel historyModel;
    private JTable historyItemsTable;
    private DefaultTableModel historyItemsModel;

    private JButton saveButton;
    private JLabel statusLabel;

    public PurchasePanel() {
        this(new PurchaseService(), new SupplierService(), new MedicineService(), AuthenticationService.getInstance());
    }

    public PurchasePanel(PurchaseService purchaseService, SupplierService supplierService,
                         MedicineService medicineService, AuthenticationService authService) {
        this.purchaseService = purchaseService;
        this.supplierService = supplierService;
        this.medicineService = medicineService;
        this.authService = authService;

        initUI();
        loadReferenceData();
    }

    private void initUI() {
        setLayout(new BorderLayout(0, 16));
        setBackground(UITheme.BG_LIGHT);
        setBorder(new EmptyBorder(20, 24, 24, 24));

        // Top Header
        JPanel titleBlock = new JPanel(new GridLayout(2, 1, 0, 4));
        titleBlock.setOpaque(false);
        JLabel pageTitle = new JLabel("Purchase Management");
        pageTitle.setFont(UITheme.FONT_TITLE);
        pageTitle.setForeground(UITheme.PRIMARY_DARK);

        statusLabel = new JLabel("Record incoming stock batches from suppliers with automated inventory updates");
        statusLabel.setFont(UITheme.FONT_REGULAR);
        statusLabel.setForeground(UITheme.TEXT_MUTED);

        titleBlock.add(pageTitle);
        titleBlock.add(statusLabel);
        add(titleBlock, BorderLayout.NORTH);

        // Tabbed View: Create Invoice vs History
        JTabbedPane tabbedPane = new JTabbedPane();
        tabbedPane.setFont(UITheme.FONT_SUBHEADER);

        tabbedPane.addTab("New Purchase Invoice", createNewPurchaseTab());
        tabbedPane.addTab("Purchase History", createHistoryTab());

        add(tabbedPane, BorderLayout.CENTER);
    }

    private JPanel createNewPurchaseTab() {
        JPanel panel = new JPanel(new BorderLayout(0, 12));
        panel.setBackground(UITheme.BG_LIGHT);
        panel.setBorder(new EmptyBorder(12, 12, 12, 12));

        // Invoice Header Form Card
        JPanel headerCard = UITheme.createCardPanel();
        headerCard.setLayout(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(4, 6, 4, 6);

        supplierCombo = new JComboBox<>();
        supplierCombo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value instanceof Supplier s) {
                    setText(s.getSupplierName() + " (ID: " + s.getSupplierID() + ")");
                } else if (value == null) {
                    setText("-- Select Supplier --");
                }
                return this;
            }
        });

        dateField = new JTextField(LocalDate.now().toString(), 10);
        UITheme.styleTextField(dateField);

        paymentMethodCombo = new JComboBox<>(new String[]{"Cash", "Credit Card", "Debit Card", "Bank Transfer", "Cheque"});

        gbc.gridx = 0; gbc.gridy = 0;
        headerCard.add(new JLabel("Supplier *"), gbc);
        gbc.gridx = 1; gbc.gridy = 0; gbc.weightx = 1.0;
        headerCard.add(supplierCombo, gbc);

        gbc.gridx = 2; gbc.gridy = 0; gbc.weightx = 0.0;
        headerCard.add(new JLabel("Purchase Date *"), gbc);
        gbc.gridx = 3; gbc.gridy = 0; gbc.weightx = 0.5;
        headerCard.add(dateField, gbc);

        gbc.gridx = 4; gbc.gridy = 0; gbc.weightx = 0.0;
        headerCard.add(new JLabel("Payment Method *"), gbc);
        gbc.gridx = 5; gbc.gridy = 0; gbc.weightx = 0.5;
        headerCard.add(paymentMethodCombo, gbc);

        panel.add(headerCard, BorderLayout.NORTH);

        // Center: Line Item Inputs + Invoice Items Table Card
        JPanel centerCard = UITheme.createCardPanel();
        centerCard.setLayout(new BorderLayout(0, 10));

        // Line Item Entry Toolbar
        JPanel itemEntryBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 4));
        itemEntryBar.setOpaque(false);

        medicineCombo = new JComboBox<>();
        medicineCombo.setPreferredSize(new Dimension(240, 32));
        medicineCombo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value instanceof Medicine m) {
                    setText(m.getMedicineName() + " [Stock: " + m.getQuantity() + "]");
                } else if (value == null) {
                    setText("-- Select Medicine --");
                }
                return this;
            }
        });

        itemQtyField = new JTextField("1", 5);
        UITheme.styleTextField(itemQtyField);

        itemPriceField = new JTextField("0.00", 8);
        UITheme.styleTextField(itemPriceField);

        JButton addItemBtn = UITheme.createPrimaryButton("+ Add to Invoice");
        JButton removeItemBtn = UITheme.createSecondaryButton("Remove Selected Item");

        itemEntryBar.add(new JLabel("Medicine:"));
        itemEntryBar.add(medicineCombo);
        itemEntryBar.add(new JLabel("Quantity:"));
        itemEntryBar.add(itemQtyField);
        itemEntryBar.add(new JLabel("Unit Price ($):"));
        itemEntryBar.add(itemPriceField);
        itemEntryBar.add(addItemBtn);
        itemEntryBar.add(removeItemBtn);

        centerCard.add(itemEntryBar, BorderLayout.NORTH);

        // Table
        String[] columns = {"Medicine ID", "Medicine Name", "Quantity", "Unit Price", "Subtotal"};
        invoiceItemsModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        invoiceItemsTable = new JTable(invoiceItemsModel);
        UITheme.styleTable(invoiceItemsTable);
        centerCard.add(new JScrollPane(invoiceItemsTable), BorderLayout.CENTER);

        panel.add(centerCard, BorderLayout.CENTER);

        // Bottom Summary & Actions
        JPanel bottomCard = UITheme.createCardPanel();
        bottomCard.setLayout(new BorderLayout(16, 0));

        JPanel totalBlock = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        totalBlock.setOpaque(false);
        JLabel totalCaption = new JLabel("Total Amount:");
        totalCaption.setFont(UITheme.FONT_TITLE);
        totalCaption.setForeground(UITheme.TEXT_PRIMARY);

        totalAmountLabel = new JLabel("$0.00");
        totalAmountLabel.setFont(UITheme.FONT_TITLE);
        totalAmountLabel.setForeground(UITheme.PRIMARY);

        totalBlock.add(totalCaption);
        totalBlock.add(totalAmountLabel);

        JPanel actionsBlock = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actionsBlock.setOpaque(false);
        saveButton = UITheme.createPrimaryButton("Save Purchase & Update Stock");
        JButton clearButton = UITheme.createSecondaryButton("Clear Invoice");

        actionsBlock.add(clearButton);
        actionsBlock.add(saveButton);

        bottomCard.add(totalBlock, BorderLayout.WEST);
        bottomCard.add(actionsBlock, BorderLayout.EAST);
        panel.add(bottomCard, BorderLayout.SOUTH);

        // Action Handlers
        addItemBtn.addActionListener(e -> addInvoiceItem());
        removeItemBtn.addActionListener(e -> removeInvoiceItem());
        clearButton.addActionListener(e -> clearInvoice());
        saveButton.addActionListener(e -> savePurchaseInvoice());

        return panel;
    }

    private JPanel createHistoryTab() {
        JPanel panel = new JPanel(new BorderLayout(0, 12));
        panel.setBackground(UITheme.BG_LIGHT);
        panel.setBorder(new EmptyBorder(12, 12, 12, 12));

        // Top Toolbar
        JPanel topBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        topBar.setOpaque(false);
        JButton refreshHistoryBtn = UITheme.createSecondaryButton("Refresh History");
        refreshHistoryBtn.addActionListener(e -> loadPurchaseHistory());
        topBar.add(refreshHistoryBtn);
        panel.add(topBar, BorderLayout.NORTH);

        // Split Pane: Purchases list on top, Items on bottom
        JSplitPane splitPane = new JSplitPane(JSplitPane.VERTICAL_SPLIT);
        splitPane.setResizeWeight(0.55);
        splitPane.setBorder(null);

        // Upper: Purchases Table Card
        JPanel upperCard = UITheme.createCardPanel();
        upperCard.setLayout(new BorderLayout(0, 6));
        JLabel upperTitle = new JLabel("Recorded Purchases (Click a row to inspect items)");
        upperTitle.setFont(UITheme.FONT_HEADER);
        upperTitle.setForeground(UITheme.TEXT_PRIMARY);
        upperCard.add(upperTitle, BorderLayout.NORTH);

        String[] cols = {"Purchase ID", "Supplier ID", "User ID", "Date", "Payment Method", "Total Amount"};
        historyModel = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        historyTable = new JTable(historyModel);
        UITheme.styleTable(historyTable);
        historyTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                int viewRow = historyTable.getSelectedRow();
                if (viewRow != -1) {
                    int modelRow = historyTable.convertRowIndexToModel(viewRow);
                    Purchase p = purchaseHistoryList.get(modelRow);
                    loadPurchaseItems(p.getPurchaseID());
                }
            }
        });
        upperCard.add(new JScrollPane(historyTable), BorderLayout.CENTER);
        splitPane.setTopComponent(upperCard);

        // Lower: Purchase Items Table Card
        JPanel lowerCard = UITheme.createCardPanel();
        lowerCard.setLayout(new BorderLayout(0, 6));
        JLabel lowerTitle = new JLabel("Purchase Line Items");
        lowerTitle.setFont(UITheme.FONT_HEADER);
        lowerTitle.setForeground(UITheme.TEXT_PRIMARY);
        lowerCard.add(lowerTitle, BorderLayout.NORTH);

        String[] itemCols = {"Item ID", "Medicine ID", "Quantity", "Purchase Price", "Subtotal"};
        historyItemsModel = new DefaultTableModel(itemCols, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        historyItemsTable = new JTable(historyItemsModel);
        UITheme.styleTable(historyItemsTable);
        lowerCard.add(new JScrollPane(historyItemsTable), BorderLayout.CENTER);
        splitPane.setBottomComponent(lowerCard);

        panel.add(splitPane, BorderLayout.CENTER);

        return panel;
    }

    private void addInvoiceItem() {
        Medicine selectedMed = (Medicine) medicineCombo.getSelectedItem();
        if (selectedMed == null) {
            JOptionPane.showMessageDialog(this, "Please select a medicine first.", "Validation", JOptionPane.WARNING_MESSAGE);
            return;
        }

        try {
            int qty = ValidationUtils.parsePositiveInt(itemQtyField.getText(), "Quantity");
            BigDecimal price = ValidationUtils.parsePositiveOrZeroDecimal(itemPriceField.getText(), "Unit Price");

            BigDecimal subtotal = price.multiply(BigDecimal.valueOf(qty)).setScale(2, RoundingMode.HALF_UP);

            PurchaseItem item = new PurchaseItem();
            item.setMedicineID(selectedMed.getMedicineID());
            item.setQuantity(qty);
            item.setPurchasePrice(price);
            item.setSubtotal(subtotal);

            invoiceItems.add(item);
            invoiceMedicineNames.add(selectedMed.getMedicineName());

            invoiceItemsModel.addRow(new Object[]{
                    selectedMed.getMedicineID(),
                    selectedMed.getMedicineName(),
                    qty,
                    FormatUtils.formatCurrency(price),
                    FormatUtils.formatCurrency(subtotal)
            });

            recalculateTotal();

            itemQtyField.setText("1");
            itemPriceField.setText("0.00");

        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Input Error", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void removeInvoiceItem() {
        int selectedRow = invoiceItemsTable.getSelectedRow();
        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(this, "Please select an item row to remove.", "Selection Required", JOptionPane.WARNING_MESSAGE);
            return;
        }
        invoiceItems.remove(selectedRow);
        invoiceMedicineNames.remove(selectedRow);
        invoiceItemsModel.removeRow(selectedRow);
        recalculateTotal();
    }

    private void recalculateTotal() {
        BigDecimal total = BigDecimal.ZERO;
        for (PurchaseItem item : invoiceItems) {
            if (item.getSubtotal() != null) {
                total = total.add(item.getSubtotal());
            }
        }
        totalAmountLabel.setText(FormatUtils.formatCurrency(total));
    }

    private void clearInvoice() {
        invoiceItems.clear();
        invoiceMedicineNames.clear();
        invoiceItemsModel.setRowCount(0);
        totalAmountLabel.setText("$0.00");
    }

    private void savePurchaseInvoice() {
        Supplier selectedSupplier = (Supplier) supplierCombo.getSelectedItem();
        if (selectedSupplier == null) {
            JOptionPane.showMessageDialog(this, "Please select a supplier.", "Validation Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        if (invoiceItems.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please add at least one line item to the invoice.", "Validation Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        Date purchaseDate;
        try {
            purchaseDate = FormatUtils.parseDate(dateField.getText());
            if (purchaseDate == null) {
                throw new IllegalArgumentException("Purchase date is required.");
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Date Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        String paymentMethod = (String) paymentMethodCombo.getSelectedItem();
        User currentUser = authService.getCurrentUser();
        int userId = (currentUser != null && currentUser.getUserID() > 0) ? currentUser.getUserID() : 1;

        BigDecimal total = BigDecimal.ZERO;
        for (PurchaseItem it : invoiceItems) {
            total = total.add(it.getSubtotal());
        }

        Purchase purchase = new Purchase();
        purchase.setSupplierID(selectedSupplier.getSupplierID());
        purchase.setUserID(userId);
        purchase.setPurchaseDate(purchaseDate);
        purchase.setPaymentMethod(paymentMethod);
        purchase.setTotalAmount(total);

        saveButton.setEnabled(false);
        statusLabel.setText("Saving purchase transaction and updating stock atomically...");

        SwingWorker<Boolean, Void> worker = new SwingWorker<>() {
            @Override
            protected Boolean doInBackground() throws Exception {
                return purchaseService.recordPurchase(purchase, new ArrayList<>(invoiceItems));
            }

            @Override
            protected void done() {
                try {
                    get();
                    clearInvoice();
                    loadReferenceData(); // reload medicines to reflect updated stock quantities
                    loadPurchaseHistory();
                    statusLabel.setText("Purchase #" + purchase.getPurchaseID() + " saved and stock incremented successfully.");
                    JOptionPane.showMessageDialog(PurchasePanel.this,
                            "Purchase #" + purchase.getPurchaseID() + " recorded successfully!\nMedicine stock has been updated.",
                            "Success", JOptionPane.INFORMATION_MESSAGE);
                } catch (Exception ex) {
                    String msg = ex.getMessage();
                    if (ex.getCause() != null) msg = ex.getCause().getMessage();
                    statusLabel.setText("Error saving purchase: " + msg);
                    JOptionPane.showMessageDialog(PurchasePanel.this,
                            "Failed to record purchase transaction: " + msg,
                            "Transaction Failed", JOptionPane.ERROR_MESSAGE);
                } finally {
                    saveButton.setEnabled(true);
                }
            }
        };
        worker.execute();
    }

    public void loadReferenceData() {
        SwingWorker<Void, Void> worker = new SwingWorker<>() {
            private List<Supplier> loadedSuppliers;
            private List<Medicine> loadedMedicines;

            @Override
            protected Void doInBackground() throws Exception {
                loadedSuppliers = supplierService.getAllSuppliers();
                loadedMedicines = medicineService.getAllMedicines();
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    suppliers.clear();
                    suppliers.addAll(loadedSuppliers);
                    supplierCombo.removeAllItems();
                    for (Supplier s : suppliers) {
                        supplierCombo.addItem(s);
                    }

                    medicines.clear();
                    medicines.addAll(loadedMedicines);
                    medicineCombo.removeAllItems();
                    for (Medicine m : medicines) {
                        medicineCombo.addItem(m);
                    }

                } catch (Exception ex) {
                    statusLabel.setText("Failed to load reference data: " + ex.getMessage());
                }
            }
        };
        worker.execute();
        loadPurchaseHistory();
    }

    private void loadPurchaseHistory() {
        SwingWorker<List<Purchase>, Void> worker = new SwingWorker<>() {
            @Override
            protected List<Purchase> doInBackground() throws Exception {
                return purchaseService.getAllPurchases();
            }

            @Override
            protected void done() {
                try {
                    List<Purchase> list = get();
                    purchaseHistoryList.clear();
                    purchaseHistoryList.addAll(list);

                    historyModel.setRowCount(0);
                    historyItemsModel.setRowCount(0);

                    for (Purchase p : list) {
                        historyModel.addRow(new Object[]{
                                p.getPurchaseID(),
                                p.getSupplierID(),
                                p.getUserID(),
                                FormatUtils.formatDate(p.getPurchaseDate()),
                                p.getPaymentMethod(),
                                FormatUtils.formatCurrency(p.getTotalAmount())
                        });
                    }
                } catch (Exception ex) {
                    statusLabel.setText("Error loading purchase history: " + ex.getMessage());
                }
            }
        };
        worker.execute();
    }

    private void loadPurchaseItems(int purchaseId) {
        SwingWorker<List<PurchaseItem>, Void> worker = new SwingWorker<>() {
            @Override
            protected List<PurchaseItem> doInBackground() throws Exception {
                return purchaseService.getItemsByPurchaseId(purchaseId);
            }

            @Override
            protected void done() {
                try {
                    List<PurchaseItem> items = get();
                    historyItemsModel.setRowCount(0);
                    for (PurchaseItem it : items) {
                        historyItemsModel.addRow(new Object[]{
                                it.getPurchaseItemID(),
                                it.getMedicineID(),
                                it.getQuantity(),
                                FormatUtils.formatCurrency(it.getPurchasePrice()),
                                FormatUtils.formatCurrency(it.getSubtotal())
                        });
                    }
                } catch (Exception ex) {
                    statusLabel.setText("Error loading line items: " + ex.getMessage());
                }
            }
        };
        worker.execute();
    }
}
