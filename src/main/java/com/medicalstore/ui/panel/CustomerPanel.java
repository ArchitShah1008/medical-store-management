package com.medicalstore.ui.panel;

import com.medicalstore.model.Customer;
import com.medicalstore.service.CustomerService;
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
 * Screen for managing customer records, profiles, and contact details.
 */
public class CustomerPanel extends JPanel {

    private final CustomerService customerService;
    private final List<Customer> customerList = new ArrayList<>();

    private JTextField searchField;
    private JTable customerTable;
    private DefaultTableModel tableModel;
    private JLabel statusLabel;
    private JButton addButton;
    private JButton editButton;
    private JButton deleteButton;
    private JButton refreshButton;

    public CustomerPanel() {
        this(new CustomerService());
    }

    public CustomerPanel(CustomerService customerService) {
        this.customerService = customerService;
        initUI();
        loadCustomers(null);
    }

    private void initUI() {
        setLayout(new BorderLayout(0, 16));
        setBackground(UITheme.BG_LIGHT);
        setBorder(new EmptyBorder(20, 24, 24, 24));

        // Top Header and Controls
        JPanel topContainer = new JPanel(new BorderLayout(0, 12));
        topContainer.setOpaque(false);

        JPanel titleBlock = new JPanel(new GridLayout(2, 1, 0, 4));
        titleBlock.setOpaque(false);
        JLabel pageTitle = new JLabel("Customer Directory");
        pageTitle.setFont(UITheme.FONT_TITLE);
        pageTitle.setForeground(UITheme.PRIMARY_DARK);

        statusLabel = new JLabel("Maintain customer profiles, prescription accounts, and contact records");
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
            loadCustomers(null);
        });

        searchPanel.add(new JLabel("Search Name:"));
        searchPanel.add(searchField);
        searchPanel.add(searchBtn);
        searchPanel.add(resetBtn);

        JPanel buttonsPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttonsPanel.setOpaque(false);
        addButton = UITheme.createPrimaryButton("+ Add Customer");
        editButton = UITheme.createSecondaryButton("Edit");
        deleteButton = UITheme.createDangerButton("Delete");
        refreshButton = UITheme.createSecondaryButton("Refresh");

        addButton.addActionListener(e -> showAddEditDialog(null));
        editButton.addActionListener(e -> {
            Customer selected = getSelectedCustomer();
            if (selected != null) {
                showAddEditDialog(selected);
            }
        });
        deleteButton.addActionListener(e -> {
            Customer selected = getSelectedCustomer();
            if (selected != null) {
                confirmAndDelete(selected);
            }
        });
        refreshButton.addActionListener(e -> loadCustomers(searchField.getText().trim()));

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

        String[] columns = {"ID", "Customer Name", "Phone", "Email", "Address"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        customerTable = new JTable(tableModel);
        UITheme.styleTable(customerTable);
        customerTable.setAutoCreateRowSorter(true);

        tableCard.add(new JScrollPane(customerTable), BorderLayout.CENTER);
        add(tableCard, BorderLayout.CENTER);
    }

    private Customer getSelectedCustomer() {
        int viewRow = customerTable.getSelectedRow();
        if (viewRow == -1) {
            JOptionPane.showMessageDialog(this, "Please select a customer from the table first.",
                    "Selection Required", JOptionPane.WARNING_MESSAGE);
            return null;
        }
        int modelRow = customerTable.convertRowIndexToModel(viewRow);
        return customerList.get(modelRow);
    }

    private void performSearch() {
        String keyword = searchField.getText().trim();
        loadCustomers(keyword.isEmpty() ? null : keyword);
    }

    public void loadCustomers(String keyword) {
        statusLabel.setText("Loading customers...");
        refreshButton.setEnabled(false);

        SwingWorker<List<Customer>, Void> worker = new SwingWorker<>() {
            @Override
            protected List<Customer> doInBackground() throws Exception {
                if (keyword != null && !keyword.isBlank()) {
                    return customerService.searchCustomers(keyword);
                }
                return customerService.getAllCustomers();
            }

            @Override
            protected void done() {
                try {
                    List<Customer> results = get();
                    customerList.clear();
                    customerList.addAll(results);

                    tableModel.setRowCount(0);
                    for (Customer c : results) {
                        tableModel.addRow(new Object[]{
                                c.getCustomerID(),
                                c.getCustomerName(),
                                c.getPhone() != null ? c.getPhone() : "-",
                                c.getEmail() != null ? c.getEmail() : "-",
                                c.getAddress() != null ? c.getAddress() : "-"
                        });
                    }

                    statusLabel.setText("Showing " + results.size() + " customers.");
                } catch (Exception ex) {
                    statusLabel.setText("Error loading customers: " + ex.getMessage());
                    JOptionPane.showMessageDialog(CustomerPanel.this,
                            "Failed to retrieve customers: " + ex.getMessage(),
                            "Database Error", JOptionPane.ERROR_MESSAGE);
                } finally {
                    refreshButton.setEnabled(true);
                }
            }
        };
        worker.execute();
    }

    private void showAddEditDialog(Customer existing) {
        boolean isEdit = existing != null;
        JDialog dialog = new JDialog((Frame) SwingUtilities.getWindowAncestor(this),
                isEdit ? "Edit Customer" : "Add New Customer", true);
        dialog.setSize(500, 520);
        dialog.setMinimumSize(new Dimension(460, 460));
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
        JLabel title = new JLabel(isEdit ? "Edit Customer Record" : "Add New Customer");
        title.setFont(UITheme.FONT_HEADER);
        title.setForeground(UITheme.PRIMARY_DARK);
        headerPanel.add(title, BorderLayout.WEST);
        mainContainer.add(headerPanel, BorderLayout.NORTH);

        // Form
        JPanel formPanel = new JPanel(new GridBagLayout());
        formPanel.setBackground(Color.WHITE);
        formPanel.setBorder(new EmptyBorder(20, 24, 20, 24));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;
        gbc.insets = new Insets(5, 4, 5, 4);

        JTextField nameField = new JTextField(20);
        JTextField phoneField = new JTextField(20);
        JTextField emailField = new JTextField(20);
        JTextField addressField = new JTextField(20);

        UITheme.styleTextField(nameField);
        UITheme.styleTextField(phoneField);
        UITheme.styleTextField(emailField);
        UITheme.styleTextField(addressField);

        if (isEdit) {
            nameField.setText(existing.getCustomerName());
            phoneField.setText(existing.getPhone() != null ? existing.getPhone() : "");
            emailField.setText(existing.getEmail() != null ? existing.getEmail() : "");
            addressField.setText(existing.getAddress() != null ? existing.getAddress() : "");
        }

        int row = 0;
        gbc.gridx = 0; gbc.gridy = row++;
        formPanel.add(new JLabel("Customer Name *"), gbc);
        gbc.gridx = 0; gbc.gridy = row++;
        formPanel.add(nameField, gbc);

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

        // Buttons Bar in BorderLayout.SOUTH
        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 14));
        btnPanel.setBackground(new Color(248, 250, 252));
        btnPanel.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, UITheme.BORDER_COLOR));

        JButton cancelBtn = UITheme.createSecondaryButton("Cancel");
        JButton saveBtn = UITheme.createPrimaryButton(isEdit ? "Update Customer" : "Save Customer");

        cancelBtn.addActionListener(e -> dialog.dispose());
        saveBtn.addActionListener(e -> {
            try {
                String name = nameField.getText().trim();
                ValidationUtils.requireNonBlank(name, "Customer Name");

                String phone = phoneField.getText().trim();
                String email = emailField.getText().trim();
                String address = addressField.getText().trim();

                Customer customer = isEdit ? existing : new Customer();
                customer.setCustomerName(name);
                customer.setPhone(phone.isEmpty() ? null : phone);
                customer.setEmail(email.isEmpty() ? null : email);
                customer.setAddress(address.isEmpty() ? null : address);

                saveBtn.setEnabled(false);
                SwingWorker<Boolean, Void> saveWorker = new SwingWorker<>() {
                    @Override
                    protected Boolean doInBackground() throws Exception {
                        if (isEdit) {
                            return customerService.updateCustomer(customer);
                        } else {
                            return customerService.addCustomer(customer);
                        }
                    }

                    @Override
                    protected void done() {
                        try {
                            get();
                            dialog.dispose();
                            loadCustomers(searchField.getText().trim());
                            JOptionPane.showMessageDialog(CustomerPanel.this,
                                    "Customer saved successfully!", "Success", JOptionPane.INFORMATION_MESSAGE);
                        } catch (Exception ex) {
                            saveBtn.setEnabled(true);
                            JOptionPane.showMessageDialog(dialog,
                                    "Failed to save customer: " + ex.getMessage(),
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

    private void confirmAndDelete(Customer customer) {
        int confirm = JOptionPane.showConfirmDialog(this,
                "Are you sure you want to delete customer '" + customer.getCustomerName() + "' (ID: " + customer.getCustomerID() + ")?\n"
                        + "This action cannot be undone.",
                "Confirm Deletion", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);

        if (confirm == JOptionPane.YES_OPTION) {
            SwingWorker<Boolean, Void> worker = new SwingWorker<>() {
                @Override
                protected Boolean doInBackground() throws Exception {
                    return customerService.deleteCustomer(customer.getCustomerID());
                }

                @Override
                protected void done() {
                    try {
                        get();
                        loadCustomers(searchField.getText().trim());
                        JOptionPane.showMessageDialog(CustomerPanel.this,
                                "Customer deleted successfully.", "Success", JOptionPane.INFORMATION_MESSAGE);
                    } catch (Exception ex) {
                        String msg = ex.getMessage();
                        if (ex.getCause() != null) msg = ex.getCause().getMessage();
                        JOptionPane.showMessageDialog(CustomerPanel.this,
                                msg, "Deletion Failed", JOptionPane.ERROR_MESSAGE);
                    }
                }
            };
            worker.execute();
        }
    }
}
