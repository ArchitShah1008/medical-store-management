package com.medicalstore.ui.panel;

import com.medicalstore.model.Customer;
import com.medicalstore.model.Medicine;
import com.medicalstore.model.Sale;
import com.medicalstore.model.SaleItem;
import com.medicalstore.model.User;
import com.medicalstore.service.AuthenticationService;
import com.medicalstore.service.CustomerService;
import com.medicalstore.service.MedicineService;
import com.medicalstore.service.SalesService;
import com.medicalstore.ui.dialog.ReceiptDialog;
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
 * Point-of-Sale (POS) and sales transaction management screen with
 * atomic stock deduction, cart management, and discount handling.
 */
public class SalesPanel extends JPanel {

    private final SalesService salesService;
    private final CustomerService customerService;
    private final MedicineService medicineService;
    private final AuthenticationService authService;

    // Cart items
    private final List<SaleItem> cartItems = new ArrayList<>();
    private final List<String> cartMedicineNames = new ArrayList<>();

    // Cached reference data
    private final List<Customer> customers = new ArrayList<>();
    private final List<Medicine> medicines = new ArrayList<>();
    private final List<Sale> salesHistoryList = new ArrayList<>();

    // Form inputs
    private JComboBox<Customer> customerCombo;
    private JTextField dateField;
    private JComboBox<Medicine> medicineCombo;
    private JLabel stockBadgeLabel;
    private JTextField itemQtyField;
    private JTextField itemPriceField;

    // Summary fields
    private JLabel subtotalLabel;
    private JTextField discountField;
    private JLabel netTotalLabel;

    // Tables
    private JTable cartTable;
    private DefaultTableModel cartModel;
    private JTable historyTable;
    private DefaultTableModel historyModel;
    private JTable historyItemsTable;
    private DefaultTableModel historyItemsModel;

    private JButton checkoutButton;
    private JLabel statusLabel;

    public SalesPanel() {
        this(new SalesService(), new CustomerService(), new MedicineService(), AuthenticationService.getInstance());
    }

    public SalesPanel(SalesService salesService, CustomerService customerService,
                      MedicineService medicineService, AuthenticationService authService) {
        this.salesService = salesService;
        this.customerService = customerService;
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
        JLabel pageTitle = new JLabel("Sales & Point of Sale (POS)");
        pageTitle.setFont(UITheme.FONT_TITLE);
        pageTitle.setForeground(UITheme.PRIMARY_DARK);

        statusLabel = new JLabel("Process retail customer prescriptions, calculate totals, and execute atomic stock deductions");
        statusLabel.setFont(UITheme.FONT_REGULAR);
        statusLabel.setForeground(UITheme.TEXT_MUTED);

        titleBlock.add(pageTitle);
        titleBlock.add(statusLabel);
        add(titleBlock, BorderLayout.NORTH);

        // Tabbed View
        JTabbedPane tabbedPane = new JTabbedPane();
        tabbedPane.setFont(UITheme.FONT_SUBHEADER);

        tabbedPane.addTab("New Sale (POS)", createPosTab());
        tabbedPane.addTab("Sales History", createHistoryTab());

        add(tabbedPane, BorderLayout.CENTER);
    }

    private JPanel createPosTab() {
        JPanel panel = new JPanel(new BorderLayout(0, 12));
        panel.setBackground(UITheme.BG_LIGHT);
        panel.setBorder(new EmptyBorder(12, 12, 12, 12));

        // Customer & Date Header Card
        JPanel headerCard = UITheme.createCardPanel();
        headerCard.setLayout(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(4, 6, 4, 6);

        customerCombo = new JComboBox<>();
        customerCombo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value instanceof Customer c) {
                    setText(c.getCustomerName() + " (ID: " + c.getCustomerID() + ")");
                } else if (value == null) {
                    setText("-- Select Customer --");
                }
                return this;
            }
        });

        dateField = new JTextField(LocalDate.now().toString(), 10);
        UITheme.styleTextField(dateField);

        gbc.gridx = 0; gbc.gridy = 0;
        headerCard.add(new JLabel("Customer *"), gbc);
        gbc.gridx = 1; gbc.gridy = 0; gbc.weightx = 1.0;
        headerCard.add(customerCombo, gbc);

        gbc.gridx = 2; gbc.gridy = 0; gbc.weightx = 0.0;
        headerCard.add(new JLabel("Sale Date *"), gbc);
        gbc.gridx = 3; gbc.gridy = 0; gbc.weightx = 0.4;
        headerCard.add(dateField, gbc);

        panel.add(headerCard, BorderLayout.NORTH);

        // Center: Item Selection & Cart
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
                    setText(m.getMedicineName() + " (" + FormatUtils.formatCurrency(m.getSellingPrice()) + ")");
                } else if (value == null) {
                    setText("-- Select Medicine --");
                }
                return this;
            }
        });

        stockBadgeLabel = new JLabel("Stock: 0");
        stockBadgeLabel.setFont(UITheme.FONT_SUBHEADER);
        stockBadgeLabel.setForeground(UITheme.TEXT_MUTED);

        medicineCombo.addActionListener(e -> {
            Medicine m = (Medicine) medicineCombo.getSelectedItem();
            if (m != null) {
                stockBadgeLabel.setText("Stock: " + m.getQuantity());
                if (m.getQuantity() == 0) {
                    stockBadgeLabel.setForeground(UITheme.DANGER);
                } else if (m.getQuantity() <= 10) {
                    stockBadgeLabel.setForeground(UITheme.WARNING);
                } else {
                    stockBadgeLabel.setForeground(UITheme.SUCCESS);
                }
                itemPriceField.setText(m.getSellingPrice() != null ? m.getSellingPrice().toPlainString() : "0.00");
            } else {
                stockBadgeLabel.setText("Stock: 0");
                stockBadgeLabel.setForeground(UITheme.TEXT_MUTED);
            }
        });

        itemQtyField = new JTextField("1", 5);
        UITheme.styleTextField(itemQtyField);

        itemPriceField = new JTextField("0.00", 7);
        UITheme.styleTextField(itemPriceField);

        JButton addItemBtn = UITheme.createPrimaryButton("+ Add to Cart");
        JButton removeItemBtn = UITheme.createSecondaryButton("Remove Item");

        itemEntryBar.add(new JLabel("Medicine:"));
        itemEntryBar.add(medicineCombo);
        itemEntryBar.add(stockBadgeLabel);
        itemEntryBar.add(new JLabel("Quantity:"));
        itemEntryBar.add(itemQtyField);
        itemEntryBar.add(new JLabel("Price ($):"));
        itemEntryBar.add(itemPriceField);
        itemEntryBar.add(addItemBtn);
        itemEntryBar.add(removeItemBtn);

        centerCard.add(itemEntryBar, BorderLayout.NORTH);

        // Cart Table
        String[] columns = {"Medicine ID", "Medicine Name", "Quantity", "Selling Price", "Subtotal"};
        cartModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        cartTable = new JTable(cartModel);
        UITheme.styleTable(cartTable);
        centerCard.add(new JScrollPane(cartTable), BorderLayout.CENTER);

        panel.add(centerCard, BorderLayout.CENTER);

        // Bottom Summary & Actions Card
        JPanel bottomCard = UITheme.createCardPanel();
        bottomCard.setLayout(new BorderLayout(16, 0));

        JPanel summaryBlock = new JPanel(new FlowLayout(FlowLayout.LEFT, 16, 0));
        summaryBlock.setOpaque(false);

        JLabel subCaption = new JLabel("Subtotal: ");
        subCaption.setFont(UITheme.FONT_SUBHEADER);
        subtotalLabel = new JLabel("$0.00");
        subtotalLabel.setFont(UITheme.FONT_SUBHEADER);

        JLabel discountCaption = new JLabel("Discount ($): ");
        discountCaption.setFont(UITheme.FONT_SUBHEADER);
        discountField = new JTextField("0.00", 6);
        UITheme.styleTextField(discountField);
        discountField.addActionListener(e -> recalculateTotals());

        JLabel netCaption = new JLabel("Net Total: ");
        netCaption.setFont(UITheme.FONT_TITLE);
        netCaption.setForeground(UITheme.TEXT_PRIMARY);

        netTotalLabel = new JLabel("$0.00");
        netTotalLabel.setFont(UITheme.FONT_TITLE);
        netTotalLabel.setForeground(UITheme.SUCCESS);

        summaryBlock.add(subCaption);
        summaryBlock.add(subtotalLabel);
        summaryBlock.add(discountCaption);
        summaryBlock.add(discountField);
        summaryBlock.add(netCaption);
        summaryBlock.add(netTotalLabel);

        JPanel actionsBlock = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actionsBlock.setOpaque(false);
        checkoutButton = UITheme.createPrimaryButton("Complete Sale & Deduct Stock");
        JButton clearButton = UITheme.createSecondaryButton("Clear Cart");

        actionsBlock.add(clearButton);
        actionsBlock.add(checkoutButton);

        bottomCard.add(summaryBlock, BorderLayout.WEST);
        bottomCard.add(actionsBlock, BorderLayout.EAST);
        panel.add(bottomCard, BorderLayout.SOUTH);

        // Handlers
        addItemBtn.addActionListener(e -> addCartItem());
        removeItemBtn.addActionListener(e -> removeCartItem());
        clearButton.addActionListener(e -> clearCart());
        checkoutButton.addActionListener(e -> processCheckout());

        return panel;
    }

    private JPanel createHistoryTab() {
        JPanel panel = new JPanel(new BorderLayout(0, 12));
        panel.setBackground(UITheme.BG_LIGHT);
        panel.setBorder(new EmptyBorder(12, 12, 12, 12));

        // Top Toolbar
        JPanel topBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        topBar.setOpaque(false);
        JButton refreshHistoryBtn = UITheme.createSecondaryButton("Refresh Sales History");
        refreshHistoryBtn.addActionListener(e -> loadSalesHistory());
        topBar.add(refreshHistoryBtn);
        panel.add(topBar, BorderLayout.NORTH);

        // Split Pane
        JSplitPane splitPane = new JSplitPane(JSplitPane.VERTICAL_SPLIT);
        splitPane.setResizeWeight(0.55);
        splitPane.setBorder(null);

        // Upper: Sales Table Card
        JPanel upperCard = UITheme.createCardPanel();
        upperCard.setLayout(new BorderLayout(0, 8));
        
        JPanel upperHeader = new JPanel(new BorderLayout());
        upperHeader.setOpaque(false);
        JLabel upperTitle = new JLabel("Completed Sales History (Select a sale to view items or print)");
        upperTitle.setFont(UITheme.FONT_HEADER);
        upperTitle.setForeground(UITheme.TEXT_PRIMARY);

        JButton printHistoryReceiptBtn = UITheme.createPrimaryButton("🖨️ Print Selected Receipt");
        printHistoryReceiptBtn.addActionListener(e -> printSelectedHistoryReceipt());

        upperHeader.add(upperTitle, BorderLayout.WEST);
        upperHeader.add(printHistoryReceiptBtn, BorderLayout.EAST);
        upperCard.add(upperHeader, BorderLayout.NORTH);

        String[] cols = {"Sale ID", "Customer ID", "User ID", "Date", "Discount", "Total Amount"};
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
                    Sale s = salesHistoryList.get(modelRow);
                    loadSaleItems(s.getSaleID());
                }
            }
        });
        upperCard.add(new JScrollPane(historyTable), BorderLayout.CENTER);
        splitPane.setTopComponent(upperCard);

        // Lower: Sale Items Table Card
        JPanel lowerCard = UITheme.createCardPanel();
        lowerCard.setLayout(new BorderLayout(0, 6));
        JLabel lowerTitle = new JLabel("Sale Line Items");
        lowerTitle.setFont(UITheme.FONT_HEADER);
        lowerTitle.setForeground(UITheme.TEXT_PRIMARY);
        lowerCard.add(lowerTitle, BorderLayout.NORTH);

        String[] itemCols = {"Item ID", "Medicine ID", "Quantity", "Selling Price", "Subtotal"};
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

    private void addCartItem() {
        Medicine selectedMed = (Medicine) medicineCombo.getSelectedItem();
        if (selectedMed == null) {
            JOptionPane.showMessageDialog(this, "Please select a medicine first.", "Validation", JOptionPane.WARNING_MESSAGE);
            return;
        }

        try {
            int qty = ValidationUtils.parsePositiveInt(itemQtyField.getText(), "Quantity");
            BigDecimal price = ValidationUtils.parsePositiveOrZeroDecimal(itemPriceField.getText(), "Selling Price");

            // Check against current stock
            if (qty > selectedMed.getQuantity()) {
                JOptionPane.showMessageDialog(this,
                        "Requested quantity (" + qty + ") exceeds available stock (" + selectedMed.getQuantity() + ").",
                        "Stock Limitation", JOptionPane.WARNING_MESSAGE);
                return;
            }

            BigDecimal subtotal = price.multiply(BigDecimal.valueOf(qty)).setScale(2, RoundingMode.HALF_UP);

            SaleItem item = new SaleItem();
            item.setMedicineID(selectedMed.getMedicineID());
            item.setQuantity(qty);
            item.setSellingPrice(price);
            item.setSubtotal(subtotal);

            cartItems.add(item);
            cartMedicineNames.add(selectedMed.getMedicineName());

            cartModel.addRow(new Object[]{
                    selectedMed.getMedicineID(),
                    selectedMed.getMedicineName(),
                    qty,
                    FormatUtils.formatCurrency(price),
                    FormatUtils.formatCurrency(subtotal)
            });

            recalculateTotals();

            itemQtyField.setText("1");

        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Input Error", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void removeCartItem() {
        int selectedRow = cartTable.getSelectedRow();
        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(this, "Please select an item row from the cart to remove.", "Selection Required", JOptionPane.WARNING_MESSAGE);
            return;
        }
        cartItems.remove(selectedRow);
        cartMedicineNames.remove(selectedRow);
        cartModel.removeRow(selectedRow);
        recalculateTotals();
    }

    private void recalculateTotals() {
        BigDecimal subtotal = BigDecimal.ZERO;
        for (SaleItem item : cartItems) {
            if (item.getSubtotal() != null) {
                subtotal = subtotal.add(item.getSubtotal());
            }
        }
        subtotalLabel.setText(FormatUtils.formatCurrency(subtotal));

        BigDecimal discount = BigDecimal.ZERO;
        try {
            discount = ValidationUtils.parsePositiveOrZeroDecimal(discountField.getText(), "Discount");
            if (discount.compareTo(subtotal) > 0) {
                discount = subtotal;
                discountField.setText(discount.toPlainString());
            }
        } catch (Exception e) {
            discount = BigDecimal.ZERO;
        }

        BigDecimal netTotal = subtotal.subtract(discount).setScale(2, RoundingMode.HALF_UP);
        netTotalLabel.setText(FormatUtils.formatCurrency(netTotal));
    }

    private void clearCart() {
        cartItems.clear();
        cartMedicineNames.clear();
        cartModel.setRowCount(0);
        discountField.setText("0.00");
        recalculateTotals();
    }

    private void processCheckout() {
        Customer selectedCustomer = (Customer) customerCombo.getSelectedItem();
        if (selectedCustomer == null) {
            JOptionPane.showMessageDialog(this, "Please select a customer.", "Validation Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        if (cartItems.isEmpty()) {
            JOptionPane.showMessageDialog(this, "The cart is empty. Please add medicines to checkout.", "Validation Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        Date saleDate;
        try {
            saleDate = FormatUtils.parseDate(dateField.getText());
            if (saleDate == null) {
                throw new IllegalArgumentException("Sale date is required.");
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Date Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        BigDecimal subtotal = BigDecimal.ZERO;
        for (SaleItem it : cartItems) {
            subtotal = subtotal.add(it.getSubtotal());
        }

        BigDecimal discount = BigDecimal.ZERO;
        try {
            discount = ValidationUtils.parsePositiveOrZeroDecimal(discountField.getText(), "Discount");
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Discount Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        if (discount.compareTo(subtotal) > 0) {
            JOptionPane.showMessageDialog(this, "Discount cannot exceed subtotal ($" + subtotal + ").", "Discount Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        BigDecimal netTotal = subtotal.subtract(discount).setScale(2, RoundingMode.HALF_UP);
        User currentUser = authService.getCurrentUser();
        int userId = (currentUser != null && currentUser.getUserID() > 0) ? currentUser.getUserID() : 1;

        Sale sale = new Sale();
        sale.setCustomerID(selectedCustomer.getCustomerID());
        sale.setUserID(userId);
        sale.setSaleDate(saleDate);
        sale.setDiscount(discount);
        sale.setTotalAmount(netTotal);

        checkoutButton.setEnabled(false);
        statusLabel.setText("Executing atomic checkout and stock deduction...");

        SwingWorker<Boolean, Void> worker = new SwingWorker<>() {
            @Override
            protected Boolean doInBackground() throws Exception {
                return salesService.recordSale(sale, new ArrayList<>(cartItems));
            }

            @Override
            protected void done() {
                try {
                    get();
                    clearCart();
                    loadReferenceData(); // reload medicines to reflect newly deducted stock
                    loadSalesHistory();
                    statusLabel.setText("Sale #" + sale.getSaleID() + " completed successfully.");
                    int printChoice = JOptionPane.showConfirmDialog(SalesPanel.this,
                            "Sale #" + sale.getSaleID() + " completed successfully!\n"
                                    + "Total: " + FormatUtils.formatCurrency(netTotal) + "\n"
                                    + "Stock has been deducted atomically.\n\n"
                                    + "Would you like to view and print the official receipt now?",
                            "Sale Completed - Receipt Available",
                            JOptionPane.YES_NO_OPTION, JOptionPane.INFORMATION_MESSAGE);
                    if (printChoice == JOptionPane.YES_OPTION) {
                        ReceiptDialog dlg = new ReceiptDialog(
                                SwingUtilities.getWindowAncestor(SalesPanel.this),
                                sale, salesService, medicineService, customerService,
                                authService.getCurrentUser() != null ? authService.getCurrentUser().getFullName() : null
                        );
                        dlg.setVisible(true);
                    }
                } catch (Exception ex) {
                    String msg = ex.getMessage();
                    if (ex.getCause() != null) msg = ex.getCause().getMessage();
                    statusLabel.setText("Sale failed: " + msg);
                    JOptionPane.showMessageDialog(SalesPanel.this,
                            "Checkout failed: " + msg,
                            "Transaction Aborted", JOptionPane.ERROR_MESSAGE);
                } finally {
                    checkoutButton.setEnabled(true);
                }
            }
        };
        worker.execute();
    }

    public void loadReferenceData() {
        SwingWorker<Void, Void> worker = new SwingWorker<>() {
            private List<Customer> loadedCustomers;
            private List<Medicine> loadedMedicines;

            @Override
            protected Void doInBackground() throws Exception {
                loadedCustomers = customerService.getAllCustomers();
                loadedMedicines = medicineService.getAllMedicines();
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    customers.clear();
                    customers.addAll(loadedCustomers);
                    customerCombo.removeAllItems();
                    for (Customer c : customers) {
                        customerCombo.addItem(c);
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
        loadSalesHistory();
    }

    private void loadSalesHistory() {
        SwingWorker<List<Sale>, Void> worker = new SwingWorker<>() {
            @Override
            protected List<Sale> doInBackground() throws Exception {
                return salesService.getAllSales();
            }

            @Override
            protected void done() {
                try {
                    List<Sale> list = get();
                    salesHistoryList.clear();
                    salesHistoryList.addAll(list);

                    historyModel.setRowCount(0);
                    historyItemsModel.setRowCount(0);

                    for (Sale s : list) {
                        historyModel.addRow(new Object[]{
                                s.getSaleID(),
                                s.getCustomerID(),
                                s.getUserID(),
                                FormatUtils.formatDate(s.getSaleDate()),
                                FormatUtils.formatCurrency(s.getDiscount()),
                                FormatUtils.formatCurrency(s.getTotalAmount())
                        });
                    }
                } catch (Exception ex) {
                    statusLabel.setText("Error loading sales history: " + ex.getMessage());
                }
            }
        };
        worker.execute();
    }

    private void loadSaleItems(int saleId) {
        SwingWorker<List<SaleItem>, Void> worker = new SwingWorker<>() {
            @Override
            protected List<SaleItem> doInBackground() throws Exception {
                return salesService.getItemsBySaleId(saleId);
            }

            @Override
            protected void done() {
                try {
                    List<SaleItem> items = get();
                    historyItemsModel.setRowCount(0);
                    for (SaleItem it : items) {
                        historyItemsModel.addRow(new Object[]{
                                it.getSaleItemID(),
                                it.getMedicineID(),
                                it.getQuantity(),
                                FormatUtils.formatCurrency(it.getSellingPrice()),
                                FormatUtils.formatCurrency(it.getSubtotal())
                        });
                    }
                } catch (Exception ex) {
                    statusLabel.setText("Error loading sale items: " + ex.getMessage());
                }
            }
        };
        worker.execute();
    }

    private void printSelectedHistoryReceipt() {
        int viewRow = historyTable.getSelectedRow();
        if (viewRow == -1) {
            JOptionPane.showMessageDialog(this,
                    "Please select a completed sale transaction from the table first.",
                    "No Sale Selected", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int modelRow = historyTable.convertRowIndexToModel(viewRow);
        Sale selectedSale = salesHistoryList.get(modelRow);
        ReceiptDialog dlg = new ReceiptDialog(
                SwingUtilities.getWindowAncestor(this),
                selectedSale, salesService, medicineService, customerService,
                authService.getCurrentUser() != null ? authService.getCurrentUser().getFullName() : null
        );
        dlg.setVisible(true);
    }
}
