package com.medicalstore.ui.panel;

import com.medicalstore.model.Supplier;
import com.medicalstore.service.SupplierService;
import com.medicalstore.util.UITheme;
import com.medicalstore.util.ValidationUtils;

import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Screen for managing suppliers and contact information.
 */
public class SupplierPanel extends JPanel {

    private final SupplierService supplierService;
    private final List<Supplier> supplierList = new ArrayList<>();

    private JTextField searchField;
    private JTable supplierTable;
    private DefaultTableModel tableModel;
    private JLabel statusLabel;
    private JButton addButton;
    private JButton editButton;
    private JButton deleteButton;
    private JButton refreshButton;

    public SupplierPanel() {
        this(new SupplierService());
    }

    public SupplierPanel(SupplierService supplierService) {
        this.supplierService = supplierService;
        initUI();
        loadSuppliers(null);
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
        JLabel pageTitle = new JLabel("Supplier Directory");
        pageTitle.setFont(UITheme.FONT_TITLE);
        pageTitle.setForeground(UITheme.PRIMARY_DARK);

        statusLabel = new JLabel("Maintain pharmaceutical vendors, distributors, and representatives");
        statusLabel.setFont(UITheme.FONT_REGULAR);
        statusLabel.setForeground(UITheme.TEXT_MUTED);

        titleBlock.add(pageTitle);
        titleBlock.add(statusLabel);
        topContainer.add(titleBlock, BorderLayout.NORTH);

        // Toolbar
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
            loadSuppliers(null);
        });

        searchPanel.add(new JLabel("Search Name:"));
        searchPanel.add(searchField);
        searchPanel.add(searchBtn);
        searchPanel.add(resetBtn);

        JPanel buttonsPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttonsPanel.setOpaque(false);
        addButton = UITheme.createPrimaryButton("+ Add Supplier");
        editButton = UITheme.createSecondaryButton("Edit");
        deleteButton = UITheme.createDangerButton("Delete");
        refreshButton = UITheme.createSecondaryButton("Refresh");

        addButton.addActionListener(e -> showAddEditDialog(null));
        editButton.addActionListener(e -> {
            Supplier selected = getSelectedSupplier();
            if (selected != null) {
                showAddEditDialog(selected);
            }
        });
        deleteButton.addActionListener(e -> {
            Supplier selected = getSelectedSupplier();
            if (selected != null) {
                confirmAndDelete(selected);
            }
        });
        refreshButton.addActionListener(e -> loadSuppliers(searchField.getText().trim()));

        buttonsPanel.add(addButton);
        buttonsPanel.add(editButton);
        buttonsPanel.add(deleteButton);
        buttonsPanel.add(refreshButton);

        toolBar.add(searchPanel, BorderLayout.WEST);
        toolBar.add(buttonsPanel, BorderLayout.EAST);
        topContainer.add(toolBar, BorderLayout.SOUTH);

        add(topContainer, BorderLayout.NORTH);

        // Table Card
        JPanel tableCard = UITheme.createCardPanel();
        tableCard.setLayout(new BorderLayout());

        String[] columns = {"ID", "Supplier Name", "Contact Person", "Phone", "Email", "Address"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        supplierTable = new JTable(tableModel);
        UITheme.styleTable(supplierTable);
        supplierTable.setAutoCreateRowSorter(true);

        tableCard.add(new JScrollPane(supplierTable), BorderLayout.CENTER);
        add(tableCard, BorderLayout.CENTER);
    }

    private Supplier getSelectedSupplier() {
        int viewRow = supplierTable.getSelectedRow();
        if (viewRow == -1) {
            JOptionPane.showMessageDialog(this, "Please select a supplier from the table first.",
                    "Selection Required", JOptionPane.WARNING_MESSAGE);
            return null;
        }
        int modelRow = supplierTable.convertRowIndexToModel(viewRow);
        return supplierList.get(modelRow);
    }

    private void performSearch() {
        String keyword = searchField.getText().trim();
        loadSuppliers(keyword.isEmpty() ? null : keyword);
    }

    public void loadSuppliers(String keyword) {
        statusLabel.setText("Loading suppliers...");
        refreshButton.setEnabled(false);

        SwingWorker<List<Supplier>, Void> worker = new SwingWorker<>() {
            @Override
            protected List<Supplier> doInBackground() throws Exception {
                if (keyword != null && !keyword.isBlank()) {
                    return supplierService.searchSuppliers(keyword);
                }
                return supplierService.getAllSuppliers();
            }

            @Override
            protected void done() {
                try {
                    List<Supplier> results = get();
                    supplierList.clear();
                    supplierList.addAll(results);

                    tableModel.setRowCount(0);
                    for (Supplier s : results) {
                        tableModel.addRow(new Object[]{
                                s.getSupplierID(),
                                s.getSupplierName(),
                                s.getContactPerson() != null ? s.getContactPerson() : "-",
                                s.getPhone() != null ? s.getPhone() : "-",
                                s.getEmail() != null ? s.getEmail() : "-",
                                s.getAddress() != null ? s.getAddress() : "-"
                        });
                    }

                    statusLabel.setText("Showing " + results.size() + " suppliers.");
                } catch (Exception ex) {
                    statusLabel.setText("Error loading suppliers: " + ex.getMessage());
                    JOptionPane.showMessageDialog(SupplierPanel.this,
                            "Failed to retrieve suppliers: " + ex.getMessage(),
                            "Database Error", JOptionPane.ERROR_MESSAGE);
                } finally {
                    refreshButton.setEnabled(true);
                }
            }
        };
        worker.execute();
    }

    private void showAddEditDialog(Supplier existing) {
        boolean isEdit = existing != null;
        JDialog dialog = new JDialog((Frame) SwingUtilities.getWindowAncestor(this),
                isEdit ? "Edit Supplier" : "Add New Supplier", true);
        dialog.setSize(500, 560);
        dialog.setMinimumSize(new Dimension(460, 480));
        dialog.setLocationRelativeTo(this);

        JPanel mainContainer = new JPanel(new BorderLayout());
        mainContainer.setBackground(Color.WHITE);

        // Top Header
        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setBackground(UITheme.BG_MINT);
        headerPanel.setBorder(new CompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UITheme.BORDER_COLOR),
                new EmptyBorder(16, 24, 16, 24)
        ));
        JLabel title = new JLabel(isEdit ? "Edit Supplier Record" : "Add New Supplier");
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
        JTextField contactField = new JTextField(20);
        JTextField phoneField = new JTextField(20);
        JTextField emailField = new JTextField(20);
        JTextField addressField = new JTextField(20);

        UITheme.styleTextField(nameField);
        UITheme.styleTextField(contactField);
        UITheme.styleTextField(phoneField);
        UITheme.styleTextField(emailField);
        UITheme.styleTextField(addressField);

        if (isEdit) {
            nameField.setText(existing.getSupplierName());
            contactField.setText(existing.getContactPerson() != null ? existing.getContactPerson() : "");
            phoneField.setText(existing.getPhone() != null ? existing.getPhone() : "");
            emailField.setText(existing.getEmail() != null ? existing.getEmail() : "");
            addressField.setText(existing.getAddress() != null ? existing.getAddress() : "");
        }

        int row = 0;
        gbc.gridx = 0; gbc.gridy = row++;
        formPanel.add(new JLabel("Supplier Name *"), gbc);
        gbc.gridx = 0; gbc.gridy = row++;
        formPanel.add(nameField, gbc);

        gbc.gridx = 0; gbc.gridy = row++;
        formPanel.add(new JLabel("Contact Person (optional)"), gbc);
        gbc.gridx = 0; gbc.gridy = row++;
        formPanel.add(contactField, gbc);

        gbc.gridx = 0; gbc.gridy = row++;
        formPanel.add(new JLabel("Phone (optional)"), gbc);
        gbc.gridx = 0; gbc.gridy = row++;
        formPanel.add(phoneField, gbc);

        gbc.gridx = 0; gbc.gridy = row++;
        formPanel.add(new JLabel("Email (optional)"), gbc);
        gbc.gridx = 0; gbc.gridy = row++;
        formPanel.add(emailField, gbc);

        gbc.gridx = 0; gbc.gridy = row++;
        formPanel.add(new JLabel("Address (optional)"), gbc);
        gbc.gridx = 0; gbc.gridy = row++;
        formPanel.add(addressField, gbc);

        mainContainer.add(new JScrollPane(formPanel), BorderLayout.CENTER);

        // Bottom Actions Bar (Guaranteed visible in BorderLayout.SOUTH)
        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 14));
        btnPanel.setBackground(new Color(248, 250, 252));
        btnPanel.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, UITheme.BORDER_COLOR));

        JButton cancelBtn = UITheme.createSecondaryButton("Cancel");
        JButton saveBtn = UITheme.createPrimaryButton(isEdit ? "Update Supplier" : "Save Supplier");

        cancelBtn.addActionListener(e -> dialog.dispose());
        saveBtn.addActionListener(e -> {
            try {
                String name = nameField.getText().trim();
                ValidationUtils.requireNonBlank(name, "Supplier Name");

                String contact = contactField.getText().trim();
                String phone = phoneField.getText().trim();
                String email = emailField.getText().trim();
                String address = addressField.getText().trim();

                Supplier supplier = isEdit ? existing : new Supplier();
                supplier.setSupplierName(name);
                supplier.setContactPerson(contact.isEmpty() ? null : contact);
                supplier.setPhone(phone.isEmpty() ? null : phone);
                supplier.setEmail(email.isEmpty() ? null : email);
                supplier.setAddress(address.isEmpty() ? null : address);

                saveBtn.setEnabled(false);
                SwingWorker<Boolean, Void> saveWorker = new SwingWorker<>() {
                    @Override
                    protected Boolean doInBackground() throws Exception {
                        if (isEdit) {
                            return supplierService.updateSupplier(supplier);
                        } else {
                            return supplierService.addSupplier(supplier);
                        }
                    }

                    @Override
                    protected void done() {
                        try {
                            get();
                            dialog.dispose();
                            loadSuppliers(searchField.getText().trim());
                            JOptionPane.showMessageDialog(SupplierPanel.this,
                                    "Supplier saved successfully!", "Success", JOptionPane.INFORMATION_MESSAGE);
                        } catch (Exception ex) {
                            saveBtn.setEnabled(true);
                            JOptionPane.showMessageDialog(dialog,
                                    "Failed to save supplier: " + ex.getMessage(),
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

    private void confirmAndDelete(Supplier supplier) {
        int confirm = JOptionPane.showConfirmDialog(this,
                "Are you sure you want to delete supplier '" + supplier.getSupplierName() + "' (ID: " + supplier.getSupplierID() + ")?\n"
                        + "This action cannot be undone.",
                "Confirm Deletion", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);

        if (confirm == JOptionPane.YES_OPTION) {
            SwingWorker<Boolean, Void> worker = new SwingWorker<>() {
                @Override
                protected Boolean doInBackground() throws Exception {
                    return supplierService.deleteSupplier(supplier.getSupplierID());
                }

                @Override
                protected void done() {
                    try {
                        get();
                        loadSuppliers(searchField.getText().trim());
                        JOptionPane.showMessageDialog(SupplierPanel.this,
                                "Supplier deleted successfully.", "Success", JOptionPane.INFORMATION_MESSAGE);
                    } catch (Exception ex) {
                        String msg = ex.getMessage();
                        if (ex.getCause() != null) msg = ex.getCause().getMessage();
                        JOptionPane.showMessageDialog(SupplierPanel.this,
                                msg, "Deletion Failed", JOptionPane.ERROR_MESSAGE);
                    }
                }
            };
            worker.execute();
        }
    }
}
