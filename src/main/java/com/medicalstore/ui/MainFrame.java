package com.medicalstore.ui;

import com.medicalstore.model.User;
import com.medicalstore.service.AuthenticationService;
import com.medicalstore.ui.panel.*;
import com.medicalstore.util.UITheme;

import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;

/**
 * Modern web-styled application shell for the Medical Store Management System.
 * Features an executive top header, web navigation bar, workspace area, and system footer.
 */
public class MainFrame extends JFrame {

    private final User currentUser;
    private final AuthenticationService authService;

    private JPanel contentPanel;
    private CardLayout cardLayout;

    // View Panels
    private DashboardPanel dashboardPanel;
    private PharmacistDashboardPanel pharmacistDashboardPanel;
    private MedicinePanel medicinePanel;
    private PurchasePanel purchasePanel;
    private SalesPanel salesPanel;
    private SupplierPanel supplierPanel;
    private CustomerPanel customerPanel;
    private UserManagementPanel userManagementPanel;

    private final List<TopNavTab> navTabs = new ArrayList<>();
    private JLabel currentModuleLabel;

    public MainFrame(User user) {
        this.currentUser = user;
        this.authService = AuthenticationService.getInstance();
        initUI();
    }

    private void initUI() {
        boolean isAdmin = authService.isAdmin();
        setTitle("Medical Store Management System - " + (isAdmin ? "Admin Portal" : "Pharmacist & Sales Clerk Portal"));
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setExtendedState(JFrame.MAXIMIZED_BOTH); // Full Screen
        setMinimumSize(new Dimension(1120, 740));
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(UITheme.BG_LIGHT);
        setContentPane(root);

        // 1. TOP SECTION: Application Header + Web Navigation Bar
        JPanel topContainer = new JPanel();
        topContainer.setLayout(new BoxLayout(topContainer, BoxLayout.Y_AXIS));
        topContainer.setBackground(Color.WHITE);

        topContainer.add(createAppHeader());
        topContainer.add(createTopNavBar());
        root.add(topContainer, BorderLayout.NORTH);

        // 2. CENTER SECTION: Main Card Workspace
        cardLayout = new CardLayout();
        contentPanel = new JPanel(cardLayout);
        contentPanel.setBackground(UITheme.BG_LIGHT);

        // Shared Customer & Medicine & Sales panels
        medicinePanel = new MedicinePanel();
        salesPanel = new SalesPanel();
        customerPanel = new CustomerPanel();

        if (isAdmin) {
            // Admin Presentation Layer matching Architecture Diagram
            dashboardPanel = new DashboardPanel(this::showView);
            supplierPanel = new SupplierPanel();
            purchasePanel = new PurchasePanel();
            userManagementPanel = new UserManagementPanel();

            contentPanel.add(dashboardPanel, "DASHBOARD");
            contentPanel.add(medicinePanel, "MEDICINES");
            contentPanel.add(supplierPanel, "SUPPLIERS");
            contentPanel.add(customerPanel, "CUSTOMERS");
            contentPanel.add(userManagementPanel, "USERS");
            contentPanel.add(purchasePanel, "PURCHASES");
            contentPanel.add(salesPanel, "SALES");
        } else {
            // Pharmacist / Sales Clerk Presentation Layer matching Architecture Diagram
            pharmacistDashboardPanel = new PharmacistDashboardPanel(this::showView);

            contentPanel.add(pharmacistDashboardPanel, "DASHBOARD");
            contentPanel.add(medicinePanel, "MEDICINES");
            contentPanel.add(salesPanel, "SALES");
            contentPanel.add(customerPanel, "CUSTOMERS");
        }

        root.add(contentPanel, BorderLayout.CENTER);

        // 3. BOTTOM SECTION: Professional System Footer
        JPanel footer = createSystemFooter();
        root.add(footer, BorderLayout.SOUTH);

        // Show default view
        String initialTitle = isAdmin ? "Admin Dashboard" : "Pharmacist / Sales Clerk Dashboard";
        showView("DASHBOARD", initialTitle);
    }

    /**
     * Top Application Header (Brand Emblem, System Title, User Chip & Logout).
     */
    private JPanel createAppHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setPreferredSize(new Dimension(0, 68));
        header.setBackground(Color.WHITE);
        header.setBorder(new MatteBorder(0, 0, 1, 0, UITheme.BORDER_COLOR));

        // Left Brand Identity
        JPanel brandPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 16, 12));
        brandPanel.setOpaque(false);

        // Green Emblem Pill with Cross
        JLabel emblem = new JLabel("+", SwingConstants.CENTER) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(UITheme.PRIMARY);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                g2.setColor(Color.WHITE);
                g2.setFont(new Font("Segoe UI", Font.BOLD, 22));
                FontMetrics fm = g2.getFontMetrics();
                int tx = (getWidth() - fm.stringWidth("+")) / 2;
                int ty = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
                g2.drawString("+", tx, ty);
                g2.dispose();
            }
        };
        emblem.setPreferredSize(new Dimension(42, 42));

        JPanel titleBlock = new JPanel(new GridLayout(2, 1, 0, 2));
        titleBlock.setOpaque(false);
        JLabel titleText = new JLabel("Medical Store Management System");
        titleText.setFont(new Font("Segoe UI", Font.BOLD, 19));
        titleText.setForeground(UITheme.PRIMARY_DARK);

        JLabel subText = new JLabel(authService.isAdmin()
                ? "Admin Portal • Full System Oversight & Management"
                : "Pharmacist & Sales Clerk Portal • Dispensary & POS");
        subText.setFont(UITheme.FONT_SMALL);
        subText.setForeground(UITheme.TEXT_MUTED);

        titleBlock.add(titleText);
        titleBlock.add(subText);

        brandPanel.add(emblem);
        brandPanel.add(titleBlock);
        header.add(brandPanel, BorderLayout.WEST);

        // Right User Profile Chip & Logout Button
        JPanel userPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 18, 14));
        userPanel.setOpaque(false);

        // Status Indicator
        JLabel statusPill = new JLabel("\u25CF Database Online");
        statusPill.setFont(UITheme.FONT_SUBHEADER);
        statusPill.setForeground(UITheme.ACCENT_GREEN_DARK);
        userPanel.add(statusPill);

        // User Avatar Circle
        String initial = (currentUser != null && !currentUser.getFullName().isBlank())
                ? currentUser.getFullName().substring(0, 1).toUpperCase() : "U";

        JLabel avatar = new JLabel(initial, SwingConstants.CENTER) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(204, 251, 241));
                g2.fillOval(0, 0, getWidth(), getHeight());
                g2.setColor(UITheme.PRIMARY_DARK);
                g2.setFont(new Font("Segoe UI", Font.BOLD, 15));
                FontMetrics fm = g2.getFontMetrics();
                int tx = (getWidth() - fm.stringWidth(getText())) / 2;
                int ty = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
                g2.drawString(getText(), tx, ty);
                g2.dispose();
            }
        };
        avatar.setPreferredSize(new Dimension(36, 36));

        JPanel userMeta = new JPanel(new GridLayout(2, 1, 0, 1));
        userMeta.setOpaque(false);
        JLabel nameLbl = new JLabel(currentUser != null ? currentUser.getFullName() : "System Operator");
        nameLbl.setFont(UITheme.FONT_SUBHEADER);
        nameLbl.setForeground(UITheme.TEXT_PRIMARY);

        JLabel roleLbl = new JLabel(currentUser != null ? "Role: " + currentUser.getRole() : "Role: Staff");
        roleLbl.setFont(UITheme.FONT_SMALL);
        roleLbl.setForeground(UITheme.PRIMARY_DARK);

        userMeta.add(nameLbl);
        userMeta.add(roleLbl);

        JButton signOutBtn = UITheme.createDangerButton("Sign Out");
        signOutBtn.setPreferredSize(new Dimension(100, 36));
        signOutBtn.addActionListener(e -> performLogout());

        userPanel.add(avatar);
        userPanel.add(userMeta);
        userPanel.add(signOutBtn);

        header.add(userPanel, BorderLayout.EAST);
        return header;
    }

    /**
     * Modern Web-Style Horizontal Navigation Bar with active tab indicators.
     */
    private JPanel createTopNavBar() {
        JPanel navBar = new JPanel(new BorderLayout());
        navBar.setPreferredSize(new Dimension(0, 50));
        navBar.setBackground(Color.WHITE);
        navBar.setBorder(new MatteBorder(0, 0, 1, 0, UITheme.BORDER_COLOR));

        JPanel tabsContainer = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
        tabsContainer.setOpaque(false);
        tabsContainer.setBorder(new EmptyBorder(0, 12, 0, 0));

        boolean isAdmin = authService.isAdmin();

        if (isAdmin) {
            // Admin Navigation matching Architecture Diagram
            tabsContainer.add(createTab("Admin Dashboard", "DASHBOARD", "Admin Dashboard"));
            tabsContainer.add(createTab("Medicine Management", "MEDICINES", "Medicine Management"));
            tabsContainer.add(createTab("Supplier Management", "SUPPLIERS", "Supplier Management"));
            tabsContainer.add(createTab("Customer Management", "CUSTOMERS", "Customer Management"));
            tabsContainer.add(createTab("User Management", "USERS", "User Management"));
            tabsContainer.add(createTab("Purchase Management", "PURCHASES", "Purchase Management"));
            tabsContainer.add(createTab("Sales & Reports", "SALES", "Sales & Reports"));
        } else {
            // Pharmacist / Sales Clerk Navigation matching Architecture Diagram
            tabsContainer.add(createTab("Pharmacist Dashboard", "DASHBOARD", "Pharmacist / Sales Clerk Dashboard"));
            tabsContainer.add(createTab("Search Medicines", "MEDICINES", "Search Medicines"));
            tabsContainer.add(createTab("Check Stock & Expiry", "STOCK_EXPIRY", "Check Stock & Expiry"));
            tabsContainer.add(createTab("Create Sale (POS)", "SALES", "Create Sale (POS)"));
            tabsContainer.add(createTab("Customer Details", "CUSTOMERS", "Customer Details"));
        }

        navBar.add(tabsContainer, BorderLayout.WEST);

        // Active breadcrumb / page indicator
        String initialTitle = isAdmin ? "Admin Dashboard" : "Pharmacist / Sales Clerk Dashboard";
        currentModuleLabel = new JLabel(initialTitle);
        currentModuleLabel.setFont(UITheme.FONT_HEADER);
        currentModuleLabel.setForeground(UITheme.PRIMARY_DARK);
        currentModuleLabel.setBorder(new EmptyBorder(0, 0, 0, 24));
        navBar.add(currentModuleLabel, BorderLayout.EAST);

        return navBar;
    }

    /**
     * Professional Web Application Bottom Footer.
     */
    private JPanel createSystemFooter() {
        JPanel footer = new JPanel(new BorderLayout());
        footer.setPreferredSize(new Dimension(0, 32));
        footer.setBackground(Color.WHITE);
        footer.setBorder(new MatteBorder(1, 0, 0, 0, UITheme.BORDER_COLOR));

        JLabel leftFoot = new JLabel("  Medical Store Management System • Version 1.0");
        leftFoot.setFont(UITheme.FONT_SMALL);
        leftFoot.setForeground(UITheme.TEXT_MUTED);

        JLabel centerFoot = new JLabel("Database: medical_store_management_system • Server: localhost:3306", SwingConstants.CENTER);
        centerFoot.setFont(UITheme.FONT_SMALL);
        centerFoot.setForeground(UITheme.TEXT_MUTED);

        String username = currentUser != null ? currentUser.getUsername() : "operator";
        JLabel rightFoot = new JLabel("Signed in: " + username + "  ");
        rightFoot.setFont(UITheme.FONT_SMALL);
        rightFoot.setForeground(UITheme.PRIMARY_DARK);

        footer.add(leftFoot, BorderLayout.WEST);
        footer.add(centerFoot, BorderLayout.CENTER);
        footer.add(rightFoot, BorderLayout.EAST);

        return footer;
    }

    /**
     * Custom Web Nav Tab Component.
     */
    private static class TopNavTab extends JButton {
        private final String cardName;
        private final String moduleTitle;
        private boolean isActive = false;
        private boolean isHovered = false;

        public TopNavTab(String text, String cardName, String moduleTitle) {
            super(text);
            this.cardName = cardName;
            this.moduleTitle = moduleTitle;

            setFont(UITheme.FONT_BUTTON);
            setFocusPainted(false);
            setBorderPainted(false);
            setContentAreaFilled(false);
            setOpaque(false);
            setCursor(new Cursor(Cursor.HAND_CURSOR));
            setPreferredSize(new Dimension(getPreferredSize().width + 24, 38));

            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    isHovered = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    isHovered = false;
                    repaint();
                }
            });
        }

        public void setActive(boolean active) {
            this.isActive = active;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_LCD_HRGB);

            int width = getWidth();
            int height = getHeight();

            if (isActive) {
                // Active State: Medical Teal with White Text
                g2.setColor(UITheme.PRIMARY);
                g2.fillRoundRect(0, 0, width, height, 8, 8);
                g2.setColor(Color.WHITE);
            } else if (isHovered) {
                // Hover State: Soft Mint Tint with Dark Teal Text
                g2.setColor(new Color(240, 253, 250));
                g2.fillRoundRect(0, 0, width, height, 8, 8);
                g2.setColor(UITheme.PRIMARY_DARK);
            } else {
                // Normal State: Transparent / White with Dark Slate Text
                g2.setColor(Color.WHITE);
                g2.fillRoundRect(0, 0, width, height, 8, 8);
                g2.setColor(UITheme.TEXT_PRIMARY);
            }

            FontMetrics fm = g2.getFontMetrics(getFont());
            int tx = (width - fm.stringWidth(getText())) / 2;
            int ty = (height - fm.getHeight()) / 2 + fm.getAscent();

            g2.setFont(getFont());
            g2.drawString(getText(), tx, ty);

            g2.dispose();
        }
    }

    private TopNavTab createTab(String text, String cardName, String moduleTitle) {
        TopNavTab tab = new TopNavTab(text, cardName, moduleTitle);
        tab.addActionListener(e -> {
            showView(cardName, moduleTitle);
            updateNavActiveState(tab);
        });
        navTabs.add(tab);
        return tab;
    }

    private void updateNavActiveState(TopNavTab activeTab) {
        for (TopNavTab t : navTabs) {
            t.setActive(t == activeTab);
        }
    }

    private void showView(String cardName, String moduleTitle) {
        if ("STOCK_EXPIRY".equals(cardName)) {
            if (medicinePanel != null) {
                medicinePanel.filterStockAndExpiry();
            }
            cardLayout.show(contentPanel, "MEDICINES");
            if (currentModuleLabel != null) {
                currentModuleLabel.setText(moduleTitle != null ? moduleTitle : "Check Stock & Expiry");
            }
            for (TopNavTab t : navTabs) {
                if ("STOCK_EXPIRY".equals(t.cardName)) {
                    updateNavActiveState(t);
                }
            }
            return;
        }

        cardLayout.show(contentPanel, cardName);
        if (currentModuleLabel != null) {
            currentModuleLabel.setText(moduleTitle != null ? moduleTitle : cardName);
        }

        switch (cardName) {
            case "DASHBOARD" -> {
                if (dashboardPanel != null) dashboardPanel.refreshData();
                if (pharmacistDashboardPanel != null) pharmacistDashboardPanel.refreshData();
            }
            case "PURCHASES" -> {
                if (purchasePanel != null) purchasePanel.loadReferenceData();
            }
            case "SALES" -> {
                if (salesPanel != null) salesPanel.loadReferenceData();
            }
            case "USERS" -> {
                if (userManagementPanel != null) userManagementPanel.loadUsers();
            }
            case "MEDICINES" -> {
                if (medicinePanel != null) medicinePanel.loadMedicines(null);
            }
            case "CUSTOMERS" -> {
                if (customerPanel != null) customerPanel.loadCustomers(null);
            }
            case "SUPPLIERS" -> {
                if (supplierPanel != null) supplierPanel.loadSuppliers(null);
            }
        }

        for (TopNavTab t : navTabs) {
            if (t.cardName.equals(cardName)) {
                updateNavActiveState(t);
            }
        }
    }

    private void performLogout() {
        int confirm = JOptionPane.showConfirmDialog(this,
                "Are you sure you want to sign out?", "Confirm Sign Out",
                JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (confirm == JOptionPane.YES_OPTION) {
            authService.logout();
            SwingUtilities.invokeLater(() -> {
                LoginFrame loginFrame = new LoginFrame();
                loginFrame.setVisible(true);
                dispose();
            });
        }
    }
}
