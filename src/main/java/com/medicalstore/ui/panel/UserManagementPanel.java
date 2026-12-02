package com.medicalstore.ui.panel;

import com.medicalstore.model.User;
import com.medicalstore.service.AuthenticationService;
import com.medicalstore.service.UserService;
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
 * Administrative panel for managing system users, credentials, and roles.
 * Never displays password hashes.
 */
public class UserManagementPanel extends JPanel {

    private final UserService userService;
    private final AuthenticationService authService;
    private final List<User> userList = new ArrayList<>();

    private JTable userTable;
    private DefaultTableModel tableModel;
    private JLabel statusLabel;
    private JButton addButton;
    private JButton editButton;
    private JButton deleteButton;
    private JButton refreshButton;

    public UserManagementPanel() {
        this(new UserService(), AuthenticationService.getInstance());
    }

    public UserManagementPanel(UserService userService, AuthenticationService authService) {
        this.userService = userService;
        this.authService = authService;
        initUI();
        loadUsers();
    }

    private void initUI() {
        setLayout(new BorderLayout(0, 16));
        setBackground(UITheme.BG_LIGHT);
        setBorder(new EmptyBorder(20, 24, 24, 24));

        // Top Header
        JPanel topContainer = new JPanel(new BorderLayout(0, 12));
        topContainer.setOpaque(false);

        JPanel titleBlock = new JPanel(new GridLayout(2, 1, 0, 4));
        titleBlock.setOpaque(false);
        JLabel pageTitle = new JLabel("System User Management");
        pageTitle.setFont(UITheme.FONT_TITLE);
        pageTitle.setForeground(UITheme.PRIMARY_DARK);

        statusLabel = new JLabel("Manage operator accounts, roles, and administrative security credentials");
        statusLabel.setFont(UITheme.FONT_REGULAR);
        statusLabel.setForeground(UITheme.TEXT_MUTED);

        titleBlock.add(pageTitle);
        titleBlock.add(statusLabel);
        topContainer.add(titleBlock, BorderLayout.NORTH);

        // Toolbar
        JPanel toolBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        toolBar.setOpaque(false);

        addButton = UITheme.createPrimaryButton("+ Add User");
        editButton = UITheme.createSecondaryButton("Edit User");
        deleteButton = UITheme.createDangerButton("Delete User");
        refreshButton = UITheme.createSecondaryButton("Refresh");

        addButton.addActionListener(e -> showAddEditDialog(null));
        editButton.addActionListener(e -> {
            User selected = getSelectedUser();
            if (selected != null) {
                showAddEditDialog(selected);
            }
        });
        deleteButton.addActionListener(e -> {
            User selected = getSelectedUser();
            if (selected != null) {
                confirmAndDelete(selected);
            }
        });
        refreshButton.addActionListener(e -> loadUsers());

        toolBar.add(addButton);
        toolBar.add(editButton);
        toolBar.add(deleteButton);
        toolBar.add(refreshButton);

        topContainer.add(toolBar, BorderLayout.SOUTH);
        add(topContainer, BorderLayout.NORTH);

        // Table Card
        JPanel tableCard = UITheme.createCardPanel();
        tableCard.setLayout(new BorderLayout());

        // Note: Password hash is NEVER exposed or displayed
        String[] columns = {"User ID", "Username", "Full Name", "Role"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        userTable = new JTable(tableModel);
        UITheme.styleTable(userTable);
        userTable.setAutoCreateRowSorter(true);

        tableCard.add(new JScrollPane(userTable), BorderLayout.CENTER);
        add(tableCard, BorderLayout.CENTER);
    }

    private User getSelectedUser() {
        int viewRow = userTable.getSelectedRow();
        if (viewRow == -1) {
            JOptionPane.showMessageDialog(this, "Please select a user from the table first.",
                    "Selection Required", JOptionPane.WARNING_MESSAGE);
            return null;
        }
        int modelRow = userTable.convertRowIndexToModel(viewRow);
        return userList.get(modelRow);
    }

    public void loadUsers() {
        statusLabel.setText("Loading user accounts...");
        refreshButton.setEnabled(false);

        SwingWorker<List<User>, Void> worker = new SwingWorker<>() {
            @Override
            protected List<User> doInBackground() throws Exception {
                return userService.getAllUsers();
            }

            @Override
            protected void done() {
                try {
                    List<User> list = get();
                    userList.clear();
                    userList.addAll(list);

                    tableModel.setRowCount(0);
                    for (User u : list) {
                        tableModel.addRow(new Object[]{
                                u.getUserID(),
                                u.getUsername(),
                                u.getFullName(),
                                u.getRole()
                        });
                    }

                    statusLabel.setText("Showing " + list.size() + " registered users.");
                } catch (Exception ex) {
                    statusLabel.setText("Failed to load users: " + ex.getMessage());
                    JOptionPane.showMessageDialog(UserManagementPanel.this,
                            "Failed to retrieve users: " + ex.getMessage(),
                            "Database Error", JOptionPane.ERROR_MESSAGE);
                } finally {
                    refreshButton.setEnabled(true);
                }
            }
        };
        worker.execute();
    }

    private void showAddEditDialog(User existing) {
        boolean isEdit = existing != null;
        JDialog dialog = new JDialog((Frame) SwingUtilities.getWindowAncestor(this),
                isEdit ? "Edit User Account" : "Add New User Account", true);
        dialog.setSize(500, 560);
        dialog.setMinimumSize(new Dimension(460, 480));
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
        JLabel title = new JLabel(isEdit ? "Edit User Account Details" : "Add New System User");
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

        JTextField usernameField = new JTextField(20);
        JTextField fullNameField = new JTextField(20);
        JComboBox<String> roleCombo = new JComboBox<>(new String[]{"Admin", "Pharmacist", "Cashier", "Staff"});
        JPasswordField passwordField = new JPasswordField(20);

        UITheme.styleTextField(usernameField);
        UITheme.styleTextField(fullNameField);
        UITheme.styleTextField(passwordField);

        if (isEdit) {
            usernameField.setText(existing.getUsername());
            fullNameField.setText(existing.getFullName());
            roleCombo.setSelectedItem(existing.getRole());
        }

        int row = 0;
        gbc.gridx = 0; gbc.gridy = row++;
        formPanel.add(new JLabel("Username *"), gbc);
        gbc.gridx = 0; gbc.gridy = row++;
        formPanel.add(usernameField, gbc);

        gbc.gridx = 0; gbc.gridy = row++;
        formPanel.add(new JLabel("Full Name *"), gbc);
        gbc.gridx = 0; gbc.gridy = row++;
        formPanel.add(fullNameField, gbc);

        gbc.gridx = 0; gbc.gridy = row++;
        formPanel.add(new JLabel("Assigned Role *"), gbc);
        gbc.gridx = 0; gbc.gridy = row++;
        formPanel.add(roleCombo, gbc);

        gbc.gridx = 0; gbc.gridy = row++;
        formPanel.add(new JLabel(isEdit ? "New Password *" : "Password *"), gbc);
        gbc.gridx = 0; gbc.gridy = row++;
        formPanel.add(passwordField, gbc);

        mainContainer.add(new JScrollPane(formPanel), BorderLayout.CENTER);

        // Buttons Bar in BorderLayout.SOUTH
        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 14));
        btnPanel.setBackground(new Color(248, 250, 252));
        btnPanel.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, UITheme.BORDER_COLOR));

        JButton cancelBtn = UITheme.createSecondaryButton("Cancel");
        JButton saveBtn = UITheme.createPrimaryButton(isEdit ? "Update User" : "Create User");

        cancelBtn.addActionListener(e -> dialog.dispose());
        saveBtn.addActionListener(e -> {
            try {
                String username = usernameField.getText().trim();
                ValidationUtils.requireNonBlank(username, "Username");

                String fullName = fullNameField.getText().trim();
                ValidationUtils.requireNonBlank(fullName, "Full Name");

                String role = (String) roleCombo.getSelectedItem();
                char[] passChars = passwordField.getPassword();
                if (passChars.length == 0) {
                    throw new IllegalArgumentException("Password is required.");
                }
                String rawPassword = new String(passChars);
                java.util.Arrays.fill(passChars, ' ');

                User user = isEdit ? existing : new User();
                user.setUsername(username);
                user.setFullName(fullName);
                user.setRole(role);

                saveBtn.setEnabled(false);
                SwingWorker<Boolean, Void> saveWorker = new SwingWorker<>() {
                    @Override
                    protected Boolean doInBackground() throws Exception {
                        if (isEdit) {
                            return userService.updateUser(user, rawPassword);
                        } else {
                            return userService.addUser(user, rawPassword);
                        }
                    }

                    @Override
                    protected void done() {
                        try {
                            get();
                            dialog.dispose();
                            loadUsers();
                            JOptionPane.showMessageDialog(UserManagementPanel.this,
                                    "User account saved successfully!", "Success", JOptionPane.INFORMATION_MESSAGE);
                        } catch (Exception ex) {
                            saveBtn.setEnabled(true);
                            JOptionPane.showMessageDialog(dialog,
                                    "Failed to save user: " + ex.getMessage(),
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

    private void confirmAndDelete(User user) {
        User currentUser = authService.getCurrentUser();
        int currentUserId = currentUser != null ? currentUser.getUserID() : 0;

        if (user.getUserID() == currentUserId) {
            JOptionPane.showMessageDialog(this,
                    "You cannot delete your own currently logged-in account.",
                    "Action Prohibited", JOptionPane.WARNING_MESSAGE);
            return;
        }

        int confirm = JOptionPane.showConfirmDialog(this,
                "Are you sure you want to delete user '" + user.getUsername() + "' (ID: " + user.getUserID() + ")?\n"
                        + "This action cannot be undone.",
                "Confirm Deletion", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);

        if (confirm == JOptionPane.YES_OPTION) {
            SwingWorker<Boolean, Void> worker = new SwingWorker<>() {
                @Override
                protected Boolean doInBackground() throws Exception {
                    return userService.deleteUser(user.getUserID(), currentUserId);
                }

                @Override
                protected void done() {
                    try {
                        get();
                        loadUsers();
                        JOptionPane.showMessageDialog(UserManagementPanel.this,
                                "User account deleted successfully.", "Success", JOptionPane.INFORMATION_MESSAGE);
                    } catch (Exception ex) {
                        String msg = ex.getMessage();
                        if (ex.getCause() != null) msg = ex.getCause().getMessage();
                        JOptionPane.showMessageDialog(UserManagementPanel.this,
                                msg, "Deletion Failed", JOptionPane.ERROR_MESSAGE);
                    }
                }
            };
            worker.execute();
        }
    }
}
