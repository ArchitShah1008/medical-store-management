package com.medicalstore.ui.panel;

import com.medicalstore.model.Medicine;
import com.medicalstore.service.MedicineService;
import com.medicalstore.util.FormatUtils;
import com.medicalstore.util.UITheme;
import com.medicalstore.util.ValidationUtils;

import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.sql.Date;
import java.util.ArrayList;
import java.util.List;

/**
 * Screen for managing medicine inventory, pricing, expiry dates, and CRUD operations.
 */
public class MedicinePanel extends JPanel {

    private final MedicineService medicineService;
    private final List<Medicine> medicineList = new ArrayList<>();

    private JTextField searchField;
    private JTable medicineTable;
    private DefaultTableModel tableModel;
    private JLabel statusLabel;
    private JButton addButton;
    private JButton editButton;
    private JButton deleteButton;
    private JButton refreshButton;

    public MedicinePanel() {
        this(new MedicineService());
    }

    public MedicinePanel(MedicineService medicineService) {
        this.medicineService = medicineService;
        initUI();
        loadMedicines(null);
    }

    private void initUI() {
        setLayout(new BorderLayout(0, 16));
        setBackground(UITheme.BG_LIGHT);
        setBorder(new EmptyBorder(20, 24, 24, 24));

        // Top Header and Controls
        JPanel topContainer = new JPanel(new BorderLayout(0, 12));
        topContainer.setOpaque(false);

        // Header Title
        JPanel titleBlock = new JPanel(new GridLayout(2, 1, 0, 4));
        titleBlock.setOpaque(false);
        JLabel pageTitle = new JLabel("Medicine Catalog & Inventory");
        pageTitle.setFont(UITheme.FONT_TITLE);
        pageTitle.setForeground(UITheme.PRIMARY_DARK);

        statusLabel = new JLabel("Manage pharmaceuticals, batch expiry dates, and retail pricing");
        statusLabel.setFont(UITheme.FONT_REGULAR);
        statusLabel.setForeground(UITheme.TEXT_MUTED);

        titleBlock.add(pageTitle);
        titleBlock.add(statusLabel);
        topContainer.add(titleBlock, BorderLayout.NORTH);

        // Action & Search Bar
        JPanel toolBar = new JPanel(new BorderLayout(12, 0));
        toolBar.setOpaque(false);

        JPanel searchPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        searchPanel.setOpaque(false);
        searchField = new JTextField(22);
        UITheme.styleTextField(searchField);
        JButton searchBtn = UITheme.createSecondaryButton("Search");
        JButton resetBtn = UITheme.createSecondaryButton("Clear");

        searchBtn.addActionListener(e -> performSearch());
        searchField.addActionListener(e -> performSearch());
        resetBtn.addActionListener(e -> {
            searchField.setText("");
            loadMedicines(null);
        });

        searchPanel.add(new JLabel("Search Name:"));
        searchPanel.add(searchField);
        searchPanel.add(searchBtn);
        searchPanel.add(resetBtn);

        JPanel buttonsPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttonsPanel.setOpaque(false);
        addButton = UITheme.createPrimaryButton("+ Add Medicine");
        editButton = UITheme.createSecondaryButton("Edit");
        deleteButton = UITheme.createDangerButton("Delete");
        refreshButton = UITheme.createSecondaryButton("Refresh");

        addButton.addActionListener(e -> showAddEditDialog(null));
        editButton.addActionListener(e -> {
            Medicine selected = getSelectedMedicine();
            if (selected != null) {
                showAddEditDialog(selected);
            }
        });
        deleteButton.addActionListener(e -> {
            Medicine selected = getSelectedMedicine();
            if (selected != null) {
                confirmAndDelete(selected);
            }
        });
        refreshButton.addActionListener(e -> loadMedicines(searchField.getText().trim()));

        buttonsPanel.add(addButton);
        buttonsPanel.add(editButton);
        buttonsPanel.add(deleteButton);
        buttonsPanel.add(refreshButton);

        toolBar.add(searchPanel, BorderLayout.WEST);
        toolBar.add(buttonsPanel, BorderLayout.EAST);
        topContainer.add(toolBar, BorderLayout.SOUTH);

        add(topContainer, BorderLayout.NORTH);

        // Table in Card Panel
        JPanel tableCard = UITheme.createCardPanel();
        tableCard.setLayout(new BorderLayout());

        String[] columns = {"ID", "Medicine Name", "Manufacturer", "Expiry Date", "Price", "Stock", "Status"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        medicineTable = new JTable(tableModel);
        UITheme.styleTable(medicineTable);
        medicineTable.setAutoCreateRowSorter(true);

        tableCard.add(new JScrollPane(medicineTable), BorderLayout.CENTER);
        add(tableCard, BorderLayout.CENTER);
    }

    private Medicine getSelectedMedicine() {
        int viewRow = medicineTable.getSelectedRow();
        if (viewRow == -1) {
            JOptionPane.showMessageDialog(this, "Please select a medicine from the table first.",
                    "Selection Required", JOptionPane.WARNING_MESSAGE);
            return null;
        }
        int modelRow = medicineTable.convertRowIndexToModel(viewRow);
        return medicineList.get(modelRow);
    }

    private void performSearch() {
        String keyword = searchField.getText().trim();
        loadMedicines(keyword.isEmpty() ? null : keyword);
    }

    public void loadMedicines(String keyword) {
        statusLabel.setText("Loading medicines...");
        refreshButton.setEnabled(false);

        SwingWorker<List<Medicine>, Void> worker = new SwingWorker<>() {
            @Override
            protected List<Medicine> doInBackground() throws Exception {
                if (keyword != null && !keyword.isBlank()) {
                    return medicineService.searchMedicines(keyword);
                }
                return medicineService.getAllMedicines();
            }

            @Override
            protected void done() {
                try {
                    List<Medicine> results = get();
                    medicineList.clear();
                    medicineList.addAll(results);

                    tableModel.setRowCount(0);
                    for (Medicine m : results) {
                        String status;
                        if (m.getQuantity() == 0) {
                            status = "Out of Stock";
                        } else if (m.getQuantity() <= 10) {
                            status = "Low Stock";
                        } else {
                            status = "In Stock";
                        }

                        tableModel.addRow(new Object[]{
                                m.getMedicineID(),
                                m.getMedicineName(),
                                m.getManufacturer() != null ? m.getManufacturer() : "-",
                                FormatUtils.formatDate(m.getExpiryDate()),
                                FormatUtils.formatCurrency(m.getSellingPrice()),
                                m.getQuantity(),
                                status
                        });
                    }

                    statusLabel.setText("Showing " + results.size() + " medicines.");
                } catch (Exception ex) {
                    statusLabel.setText("Error loading medicines: " + ex.getMessage());
                    JOptionPane.showMessageDialog(MedicinePanel.this,
                            "Failed to retrieve medicines: " + ex.getMessage(),
                            "Database Error", JOptionPane.ERROR_MESSAGE);
                } finally {
                    refreshButton.setEnabled(true);
                }
            }
        };
        worker.execute();
    }

    private void showAddEditDialog(Medicine existing) {
        boolean isEdit = existing != null;
        JDialog dialog = new JDialog((Frame) SwingUtilities.getWindowAncestor(this),
                isEdit ? "Edit Medicine" : "Add New Medicine", true);
        dialog.setSize(520, 600);
        dialog.setMinimumSize(new Dimension(460, 520));
        dialog.setLocationRelativeTo(this);

        JPanel mainContainer = new JPanel(new BorderLayout());
        mainContainer.setBackground(Color.WHITE);

        // Header
        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setBackground(UITheme.BG_MINT);
        headerPanel.setBorder(new CompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UITheme.BORDER_COLOR),
                new EmptyBorder(16, 24, 16, 24)
        ));
        JLabel title = new JLabel(isEdit ? "Edit Medicine Record" : "Add New Medicine");
        title.setFont(UITheme.FONT_HEADER);
        title.setForeground(UITheme.PRIMARY_DARK);
        headerPanel.add(title, BorderLayout.WEST);
        mainContainer.add(headerPanel, BorderLayout.NORTH);

        // Center Form
        JPanel formPanel = new JPanel(new GridBagLayout());
        formPanel.setBackground(Color.WHITE);
        formPanel.setBorder(new EmptyBorder(20, 24, 20, 24));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;
        gbc.insets = new Insets(5, 4, 5, 4);

        JTextField nameField = new JTextField(20);
        JTextField mfgField = new JTextField(20);
        JTextField expiryField = new JTextField(20);
        JTextField priceField = new JTextField(20);
        JTextField qtyField = new JTextField(20);

        UITheme.styleTextField(nameField);
        UITheme.styleTextField(mfgField);
        UITheme.styleTextField(expiryField);
        UITheme.styleTextField(priceField);
        UITheme.styleTextField(qtyField);

        if (isEdit) {
            nameField.setText(existing.getMedicineName());
            mfgField.setText(existing.getManufacturer() != null ? existing.getManufacturer() : "");
            expiryField.setText(existing.getExpiryDate() != null ? existing.getExpiryDate().toString() : "");
            priceField.setText(existing.getSellingPrice() != null ? existing.getSellingPrice().toPlainString() : "0.00");
            qtyField.setText(String.valueOf(existing.getQuantity()));
        }

        int row = 0;
        gbc.gridx = 0; gbc.gridy = row++;
        formPanel.add(new JLabel("Medicine Name *"), gbc);
        gbc.gridx = 0; gbc.gridy = row++;
        formPanel.add(nameField, gbc);

        gbc.gridx = 0; gbc.gridy = row++;
        formPanel.add(new JLabel("Manufacturer (optional)"), gbc);
        gbc.gridx = 0; gbc.gridy = row++;
        formPanel.add(mfgField, gbc);

        gbc.gridx = 0; gbc.gridy = row++;
        formPanel.add(new JLabel("Expiry Date (YYYY-MM-DD, optional)"), gbc);
        gbc.gridx = 0; gbc.gridy = row++;
        formPanel.add(expiryField, gbc);

        gbc.gridx = 0; gbc.gridy = row++;
        formPanel.add(new JLabel("Selling Price ($) *"), gbc);
        gbc.gridx = 0; gbc.gridy = row++;
        formPanel.add(priceField, gbc);

        gbc.gridx = 0; gbc.gridy = row++;
        formPanel.add(new JLabel("Stock Quantity *"), gbc);
        gbc.gridx = 0; gbc.gridy = row++;
        formPanel.add(qtyField, gbc);

        mainContainer.add(new JScrollPane(formPanel), BorderLayout.CENTER);

        // Buttons Bar in BorderLayout.SOUTH
        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 14));
        btnPanel.setBackground(new Color(248, 250, 252));
        btnPanel.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, UITheme.BORDER_COLOR));

        JButton cancelBtn = UITheme.createSecondaryButton("Cancel");
        JButton saveBtn = UITheme.createPrimaryButton(isEdit ? "Update Medicine" : "Save Medicine");

        cancelBtn.addActionListener(e -> dialog.dispose());
        saveBtn.addActionListener(e -> {
            try {
                String name = nameField.getText().trim();
                ValidationUtils.requireNonBlank(name, "Medicine Name");

                String mfg = mfgField.getText().trim();
                if (mfg.isEmpty()) mfg = null;

                Date expiry = FormatUtils.parseDate(expiryField.getText().trim());
                BigDecimal price = ValidationUtils.parsePositiveOrZeroDecimal(priceField.getText(), "Selling Price");
                int qty = ValidationUtils.parseNonNegativeInt(qtyField.getText(), "Stock Quantity");

                Medicine med = isEdit ? existing : new Medicine();
                med.setMedicineName(name);
                med.setManufacturer(mfg);
                med.setExpiryDate(expiry);
                med.setSellingPrice(price);
                med.setQuantity(qty);

                saveBtn.setEnabled(false);
                SwingWorker<Boolean, Void> saveWorker = new SwingWorker<>() {
                    @Override
                    protected Boolean doInBackground() throws Exception {
                        if (isEdit) {
                            return medicineService.updateMedicine(med);
                        } else {
                            return medicineService.addMedicine(med);
                        }
                    }

                    @Override
                    protected void done() {
                        try {
                            get();
                            dialog.dispose();
                            loadMedicines(searchField.getText().trim());
                            JOptionPane.showMessageDialog(MedicinePanel.this,
                                    "Medicine saved successfully!", "Success", JOptionPane.INFORMATION_MESSAGE);
                        } catch (Exception ex) {
                            saveBtn.setEnabled(true);
                            JOptionPane.showMessageDialog(dialog,
                                    "Failed to save medicine: " + ex.getMessage(),
                                    "Save Error", JOptionPane.ERROR_MESSAGE);
                        }
                    }
                };
                saveWorker.execute();

            } catch (IllegalArgumentException valEx) {
                JOptionPane.showMessageDialog(dialog, valEx.getMessage(), "Validation Error", JOptionPane.WARNING_MESSAGE);
            }
        });

        btnPanel.add(cancelBtn);
        btnPanel.add(saveBtn);
        mainContainer.add(btnPanel, BorderLayout.SOUTH);

        dialog.setContentPane(mainContainer);
        dialog.setVisible(true);
    }

    private void confirmAndDelete(Medicine medicine) {
        int confirm = JOptionPane.showConfirmDialog(this,
                "Are you sure you want to delete '" + medicine.getMedicineName() + "' (ID: " + medicine.getMedicineID() + ")?\n"
                        + "This action cannot be undone.",
                "Confirm Deletion", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);

        if (confirm == JOptionPane.YES_OPTION) {
            SwingWorker<Boolean, Void> worker = new SwingWorker<>() {
                @Override
                protected Boolean doInBackground() throws Exception {
                    return medicineService.deleteMedicine(medicine.getMedicineID());
                }

                @Override
                protected void done() {
                    try {
                        get();
                        loadMedicines(searchField.getText().trim());
                        JOptionPane.showMessageDialog(MedicinePanel.this,
                                "Medicine deleted successfully.", "Success", JOptionPane.INFORMATION_MESSAGE);
                    } catch (Exception ex) {
                        String msg = ex.getMessage();
                        if (ex.getCause() != null) msg = ex.getCause().getMessage();
                        JOptionPane.showMessageDialog(MedicinePanel.this,
                                msg, "Deletion Failed", JOptionPane.ERROR_MESSAGE);
                    }
                }
            };
            worker.execute();
        }
    }

    /**
     * Programmatic search trigger from the Pharmacist / Admin dashboard.
     */
    public void focusSearch(String keyword) {
        if (searchField != null) {
            searchField.setText(keyword != null ? keyword : "");
            searchField.requestFocusInWindow();
            performSearch();
        }
    }

    /**
     * Programmatic stock and expiry inspection trigger from the Pharmacist dashboard.
     */
    public void filterStockAndExpiry() {
        if (searchField != null) {
            searchField.setText("");
        }
        if (statusLabel != null) {
            statusLabel.setText("Inspection Mode: Low Stock (< 10 units) & Upcoming Expiry batches highlighted");
        }
        loadMedicines(null);
    }
}
