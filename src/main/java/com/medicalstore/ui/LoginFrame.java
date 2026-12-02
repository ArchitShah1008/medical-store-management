package com.medicalstore.ui;

import com.medicalstore.model.User;
import com.medicalstore.service.AuthenticationService;
import com.medicalstore.service.UserService;
import com.medicalstore.util.UITheme;
import com.medicalstore.util.ValidationUtils;

import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.geom.GeneralPath;
import java.awt.geom.RoundRectangle2D;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.net.URL;
import java.util.Optional;

/**
 * Full-screen modern split-view authentication window for the Medical Store Management System.
 * Features side-by-side branded artwork and an integrated Login / Registration switcher.
 */
public class LoginFrame extends JFrame {

    private final AuthenticationService authService;
    private final UserService userService;

    // CardLayout container for Left Panel (switches between Login and Register)
    private JPanel formCardPanel;
    private CardLayout formCardLayout;

    // Login Form Components
    private JTextField loginUserField;
    private JPasswordField loginPassField;
    private JButton loginButton;
    private JLabel loginStatusLabel;

    // Register Form Components
    private JTextField regFullNameField;
    private JTextField regUserField;
    private JComboBox<String> regRoleCombo;
    private JPasswordField regPassField;
    private JPasswordField regConfirmPassField;
    private JButton regSubmitButton;
    private JLabel regStatusLabel;

    public LoginFrame() {
        this(AuthenticationService.getInstance(), new UserService());
    }

    public LoginFrame(AuthenticationService authService, UserService userService) {
        this.authService = authService;
        this.userService = userService;
        initUI();
    }

    private void initUI() {
        setTitle("Medical Store Management System - Authentication");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setExtendedState(JFrame.MAXIMIZED_BOTH); // Full Screen
        setMinimumSize(new Dimension(1080, 700));
        setLocationRelativeTo(null);

        // Outer Canvas with rich medical teal background as in design reference
        JPanel outerCanvas = new JPanel(new GridBagLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Image bg = getPillsBackgroundImage();
                if (bg != null) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    int w = getWidth();
                    int h = getHeight();
                    int imgW = bg.getWidth(null);
                    int imgH = bg.getHeight(null);
                    if (imgW > 0 && imgH > 0) {
                        double scale = Math.max((double) w / imgW, (double) h / imgH);
                        int drawW = (int) (imgW * scale);
                        int drawH = (int) (imgH * scale);
                        int drawX = (w - drawW) / 2;
                        int drawY = (h - drawH) / 2;
                        g2.drawImage(bg, drawX, drawY, drawW, drawH, null);
                    }
                    // Deep rich medical teal veil overlay (#0D9488 with 85% opacity)
                    g2.setColor(new Color(13, 148, 136, 215));
                    g2.fillRect(0, 0, w, h);
                    g2.dispose();
                }
            }
        };
        outerCanvas.setBackground(new Color(13, 148, 136)); // Vibrant medical teal (#0D9488)
        setContentPane(outerCanvas);

        // Center Split Container (Two-column layout: Form on Left, Graphic on Right)
        JPanel splitContainer = new JPanel(new GridLayout(1, 2, 0, 0));
        splitContainer.setPreferredSize(new Dimension(1060, 680));
        splitContainer.setMaximumSize(new Dimension(1120, 720));
        splitContainer.setBackground(Color.WHITE);
        splitContainer.setBorder(new CompoundBorder(
                new LineBorder(new Color(20, 184, 166), 2, true),
                new EmptyBorder(0, 0, 0, 0)
        ));

        // 1. LEFT HALF: Interactive Form Cards (Login / Register)
        JPanel leftColumn = new JPanel(new BorderLayout());
        leftColumn.setBackground(Color.WHITE);

        formCardLayout = new CardLayout();
        formCardPanel = new JPanel(formCardLayout);
        formCardPanel.setOpaque(false);

        formCardPanel.add(createLoginCard(), "LOGIN");
        formCardPanel.add(createRegisterCard(), "REGISTER");

        leftColumn.add(formCardPanel, BorderLayout.CENTER);
        splitContainer.add(leftColumn);

        // 2. RIGHT HALF: Branded Medical Illustration Showcase
        JPanel rightColumn = createIllustrationColumn();
        splitContainer.add(rightColumn);

        outerCanvas.add(splitContainer);
    }

    private JPanel createLoginCard() {
        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(Color.WHITE);
        card.setBorder(new EmptyBorder(45, 50, 45, 50));

        // Brand Title
        JLabel brandTitle = new JLabel("MEDICAL STORE");
        brandTitle.setFont(UITheme.FONT_TITLE_LARGE);
        brandTitle.setForeground(UITheme.PRIMARY_DARK);
        brandTitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel brandSub = new JLabel("Management System");
        brandSub.setFont(UITheme.FONT_SUBHEADER);
        brandSub.setForeground(UITheme.TEXT_MUTED);
        brandSub.setAlignmentX(Component.LEFT_ALIGNMENT);

        card.add(brandTitle);
        card.add(Box.createVerticalStrut(4));
        card.add(brandSub);
        card.add(Box.createVerticalStrut(32));

        // Inputs
        JLabel userLbl = new JLabel("Username / ID");
        userLbl.setFont(UITheme.FONT_SUBHEADER);
        userLbl.setForeground(UITheme.TEXT_PRIMARY);
        userLbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(userLbl);
        card.add(Box.createVerticalStrut(6));

        loginUserField = new JTextField();
        loginUserField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        UITheme.styleTextField(loginUserField);
        loginUserField.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(loginUserField);

        card.add(Box.createVerticalStrut(18));

        JLabel passLbl = new JLabel("Password");
        passLbl.setFont(UITheme.FONT_SUBHEADER);
        passLbl.setForeground(UITheme.TEXT_PRIMARY);
        passLbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(passLbl);
        card.add(Box.createVerticalStrut(6));

        loginPassField = new JPasswordField();
        loginPassField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        UITheme.styleTextField(loginPassField);
        loginPassField.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(loginPassField);

        card.add(Box.createVerticalStrut(10));

        loginStatusLabel = new JLabel(" ");
        loginStatusLabel.setFont(UITheme.FONT_SMALL);
        loginStatusLabel.setForeground(UITheme.DANGER);
        loginStatusLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(loginStatusLabel);

        card.add(Box.createVerticalStrut(16));

        // Sign In Button
        loginButton = UITheme.createPrimaryButton("Login to Portal");
        loginButton.setFont(new Font("Segoe UI", Font.BOLD, 14));
        loginButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        loginButton.setAlignmentX(Component.LEFT_ALIGNMENT);
        loginButton.addActionListener(e -> performLogin());
        card.add(loginButton);

        card.add(Box.createVerticalStrut(24));

        // Switch to Register Link
        JPanel switchPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 6, 0));
        switchPanel.setOpaque(false);
        switchPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
        switchPanel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel promptText = new JLabel("Don't have an account?");
        promptText.setFont(UITheme.FONT_REGULAR);
        promptText.setForeground(UITheme.TEXT_MUTED);

        JLabel createLink = new JLabel("Create Account");
        createLink.setFont(UITheme.FONT_BUTTON);
        createLink.setForeground(UITheme.PRIMARY);
        createLink.setCursor(new Cursor(Cursor.HAND_CURSOR));
        createLink.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                formCardLayout.show(formCardPanel, "REGISTER");
            }
        });

        switchPanel.add(promptText);
        switchPanel.add(createLink);
        card.add(switchPanel);

        card.add(Box.createVerticalGlue());

        // Footer
        JLabel footLbl = new JLabel("Medical Store Management System • v1.0");
        footLbl.setFont(UITheme.FONT_SMALL);
        footLbl.setForeground(new Color(148, 163, 184));
        footLbl.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(footLbl);

        KeyAdapter enterKey = new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) performLogin();
            }
        };
        loginUserField.addKeyListener(enterKey);
        loginPassField.addKeyListener(enterKey);

        return card;
    }

    private JPanel createRegisterCard() {
        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(Color.WHITE);
        card.setBorder(new EmptyBorder(35, 50, 35, 50));

        JLabel brandTitle = new JLabel("Create Account");
        brandTitle.setFont(UITheme.FONT_TITLE_LARGE);
        brandTitle.setForeground(UITheme.PRIMARY_DARK);
        brandTitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel brandSub = new JLabel("Register as a staff member, pharmacist, or administrator");
        brandSub.setFont(UITheme.FONT_SMALL);
        brandSub.setForeground(UITheme.TEXT_MUTED);
        brandSub.setAlignmentX(Component.LEFT_ALIGNMENT);

        card.add(brandTitle);
        card.add(Box.createVerticalStrut(4));
        card.add(brandSub);
        card.add(Box.createVerticalStrut(20));

        // Form Fields
        JLabel nameLbl = new JLabel("Full Name *");
        nameLbl.setFont(UITheme.FONT_SUBHEADER);
        nameLbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(nameLbl);
        card.add(Box.createVerticalStrut(4));

        regFullNameField = new JTextField();
        regFullNameField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        UITheme.styleTextField(regFullNameField);
        regFullNameField.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(regFullNameField);

        card.add(Box.createVerticalStrut(10));

        JLabel userLbl = new JLabel("Username *");
        userLbl.setFont(UITheme.FONT_SUBHEADER);
        userLbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(userLbl);
        card.add(Box.createVerticalStrut(4));

        regUserField = new JTextField();
        regUserField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        UITheme.styleTextField(regUserField);
        regUserField.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(regUserField);

        card.add(Box.createVerticalStrut(10));

        JLabel roleLbl = new JLabel("Role *");
        roleLbl.setFont(UITheme.FONT_SUBHEADER);
        roleLbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(roleLbl);
        card.add(Box.createVerticalStrut(4));

        regRoleCombo = new JComboBox<>(new String[]{"Pharmacist", "Cashier", "Staff", "Admin"});
        regRoleCombo.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        regRoleCombo.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(regRoleCombo);

        card.add(Box.createVerticalStrut(10));

        JLabel passLbl = new JLabel("Password *");
        passLbl.setFont(UITheme.FONT_SUBHEADER);
        passLbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(passLbl);
        card.add(Box.createVerticalStrut(4));

        regPassField = new JPasswordField();
        regPassField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        UITheme.styleTextField(regPassField);
        regPassField.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(regPassField);

        card.add(Box.createVerticalStrut(10));

        JLabel confLbl = new JLabel("Confirm Password *");
        confLbl.setFont(UITheme.FONT_SUBHEADER);
        confLbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(confLbl);
        card.add(Box.createVerticalStrut(4));

        regConfirmPassField = new JPasswordField();
        regConfirmPassField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        UITheme.styleTextField(regConfirmPassField);
        regConfirmPassField.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(regConfirmPassField);

        card.add(Box.createVerticalStrut(8));

        regStatusLabel = new JLabel(" ");
        regStatusLabel.setFont(UITheme.FONT_SMALL);
        regStatusLabel.setForeground(UITheme.DANGER);
        regStatusLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(regStatusLabel);

        card.add(Box.createVerticalStrut(10));

        // Submit Button
        regSubmitButton = UITheme.createPrimaryButton("Register Account");
        regSubmitButton.setFont(new Font("Segoe UI", Font.BOLD, 14));
        regSubmitButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        regSubmitButton.setAlignmentX(Component.LEFT_ALIGNMENT);
        regSubmitButton.addActionListener(e -> performRegister());
        card.add(regSubmitButton);

        card.add(Box.createVerticalStrut(14));

        // Back to Login link
        JPanel backPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 6, 0));
        backPanel.setOpaque(false);
        backPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
        backPanel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel backText = new JLabel("Already registered?");
        backText.setFont(UITheme.FONT_REGULAR);
        backText.setForeground(UITheme.TEXT_MUTED);

        JLabel backLink = new JLabel("Back to Login");
        backLink.setFont(UITheme.FONT_BUTTON);
        backLink.setForeground(UITheme.PRIMARY);
        backLink.setCursor(new Cursor(Cursor.HAND_CURSOR));
        backLink.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                formCardLayout.show(formCardPanel, "LOGIN");
            }
        });

        backPanel.add(backText);
        backPanel.add(backLink);
        card.add(backPanel);

        return card;
    }

    private Image pillsBgImage;

    /**
     * Loads the high-resolution medicine pills background image from resources or disk.
     */
    private Image getPillsBackgroundImage() {
        if (pillsBgImage != null) {
            return pillsBgImage;
        }
        try {
            URL resource = getClass().getResource("/images/medicine_pills_bg.jpg");
            if (resource == null) {
                resource = getClass().getResource("/images/medicine_pills_bg.png");
            }
            if (resource != null) {
                pillsBgImage = ImageIO.read(resource);
            } else {
                File file = new File("src/main/resources/images/medicine_pills_bg.jpg");
                if (!file.exists()) {
                    file = new File("src/main/resources/images/medicine_pills_bg.png");
                }
                if (file.exists()) {
                    pillsBgImage = ImageIO.read(file);
                }
            }
        } catch (Exception ignored) {
        }
        return pillsBgImage;
    }

    /**
     * Creates the right-side showcase column matching the reference design in Image 4
     * with the medicine pills background image and crisp branded typography.
     */
    private JPanel createIllustrationColumn() {
        return new JPanel() {
            {
                setBackground(new Color(230, 247, 248)); // Clean medical soft cyan/mint (#E6F7F8)
            }

            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_LCD_HRGB);
                g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
                g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

                int width = getWidth();
                int height = getHeight();
                int cx = width / 2;
                int cy = height / 2;

                // 1. Draw Medicine Pills Background Image
                Image bg = getPillsBackgroundImage();
                if (bg != null) {
                    int imgW = bg.getWidth(null);
                    int imgH = bg.getHeight(null);
                    if (imgW > 0 && imgH > 0) {
                        double scale = Math.max((double) width / imgW, (double) height / imgH);
                        int drawW = (int) (imgW * scale);
                        int drawH = (int) (imgH * scale);
                        int drawX = (width - drawW) / 2;
                        int drawY = (height - drawH) / 2;
                        g2.drawImage(bg, drawX, drawY, drawW, drawH, null);
                    }
                    // Soft translucent medical veil overlay for readability while keeping pills visible
                    g2.setColor(new Color(230, 247, 248, 160));
                    g2.fillRect(0, 0, width, height);
                }

                // 2. Draw Subtle Background Concentric Circular Orbits
                g2.setColor(new Color(13, 148, 136, 120));
                g2.setStroke(new BasicStroke(2.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 0, new float[]{6, 6}, 0));
                g2.drawOval(cx - 160, cy - 160, 320, 320);
                g2.drawOval(cx - 210, cy - 210, 420, 420);

                // 3. Draw Center Pill Card (with soft elevated shadow)
                g2.setColor(new Color(0, 0, 0, 25));
                g2.fillRoundRect(cx - 130 + 3, cy - 65 + 4, 260, 130, 24, 24);

                g2.setColor(Color.WHITE);
                g2.fillRoundRect(cx - 130, cy - 65, 260, 130, 24, 24);
                g2.setColor(new Color(153, 246, 228));
                g2.setStroke(new BasicStroke(2.0f));
                g2.drawRoundRect(cx - 130, cy - 65, 260, 130, 24, 24);

                // Center Icon + Text (Exact Name Preserved)
                g2.setColor(UITheme.PRIMARY);
                g2.setFont(new Font("Segoe UI", Font.BOLD, 28));
                FontMetrics fmCross = g2.getFontMetrics();
                g2.drawString("+", cx - fmCross.stringWidth("+") / 2, cy - 18);

                g2.setColor(UITheme.PRIMARY_DARK);
                g2.setFont(new Font("Segoe UI", Font.BOLD, 17));
                FontMetrics fm1 = g2.getFontMetrics();
                g2.drawString("MEDICAL STORE", cx - fm1.stringWidth("MEDICAL STORE") / 2, cy + 12);

                g2.setColor(UITheme.TEXT_MUTED);
                g2.setFont(new Font("Segoe UI", Font.PLAIN, 12));
                FontMetrics fm2 = g2.getFontMetrics();
                g2.drawString("Management System", cx - fm2.stringWidth("Management System") / 2, cy + 32);

                // 4. Draw 8 Circular Pharmacy Icon Badges around orbit (replacing text with medical icons)
                int radius = 185;
                int badgeDiameter = 50;
                int badgeRadius = badgeDiameter / 2;

                for (int i = 0; i < 8; i++) {
                    // Start from Top (-90°) and rotate clockwise matching reference image:
                    // i=0: Top (-90°) -> IV Drip Bag
                    // i=1: Top-Right (-45°) -> Heart Pulse
                    // i=2: Right (0°) -> Syringe
                    // i=3: Bottom-Right (45°) -> First Aid Kit
                    // i=4: Bottom (90°) -> Lab Flask & Test Tube
                    // i=5: Bottom-Left (135°) -> Prescription Clipboard
                    // i=6: Left (180°) -> Two-Tone Capsule & Tablet
                    // i=7: Top-Left (225°) -> Stethoscope
                    double angle = Math.toRadians(-90 + i * 45);
                    int bx = (int) (cx + radius * Math.cos(angle));
                    int by = (int) (cy + radius * Math.sin(angle));

                    // Soft drop shadow
                    g2.setColor(new Color(0, 0, 0, 22));
                    g2.fillOval(bx - badgeRadius + 1, by - badgeRadius + 2, badgeDiameter, badgeDiameter);

                    // White circular badge background
                    g2.setColor(Color.WHITE);
                    g2.fillOval(bx - badgeRadius, by - badgeRadius, badgeDiameter, badgeDiameter);

                    // Medical teal border ring
                    g2.setColor(new Color(13, 148, 136));
                    g2.setStroke(new BasicStroke(1.6f));
                    g2.drawOval(bx - badgeRadius, by - badgeRadius, badgeDiameter, badgeDiameter);

                    // Draw the individual medical vector icon inside the badge
                    drawOrbitalIcon(g2, i, bx, by);
                }

                g2.dispose();
            }
        };
    }

    /**
     * Renders small detailed medical icons inside orbital badges matching the reference design.
     */
    private void drawOrbitalIcon(Graphics2D g2, int iconIndex, int bx, int by) {
        Graphics2D g = (Graphics2D) g2.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

        switch (iconIndex) {
            case 0: // IV Drip Bag (Top)
                drawIvBag(g, bx, by);
                break;
            case 1: // Heart with ECG Pulse (Top-Right)
                drawHeartPulse(g, bx, by);
                break;
            case 2: // Syringe / Injection (Right)
                drawSyringe(g, bx, by);
                break;
            case 3: // First Aid Medical Kit (Bottom-Right)
                drawFirstAidKit(g, bx, by);
                break;
            case 4: // Chemical Lab Flask & Test Tube (Bottom)
                drawLabFlask(g, bx, by);
                break;
            case 5: // Prescription Clipboard (Bottom-Left)
                drawClipboard(g, bx, by);
                break;
            case 6: // Two-Tone Capsule & Tablet (Left)
                drawCapsulePill(g, bx, by);
                break;
            case 7: // Stethoscope (Top-Left)
                drawStethoscope(g, bx, by);
                break;
        }
        g.dispose();
    }

    private void drawIvBag(Graphics2D g, int cx, int cy) {
        int bw = 14;
        int bh = 20;
        int bx = cx - bw / 2;
        int by = cy - bh / 2 + 1;

        // Top hanger loop
        g.setColor(new Color(14, 165, 233));
        g.setStroke(new BasicStroke(1.5f));
        g.drawArc(cx - 3, by - 4, 6, 6, 0, 180);

        // IV bag rounded rectangle
        g.setColor(new Color(224, 242, 254));
        g.fillRoundRect(bx, by, bw, bh, 6, 6);

        // Liquid in bag (half filled)
        g.setColor(new Color(56, 189, 248));
        g.fillRoundRect(bx + 1, by + 7, bw - 2, bh - 8, 4, 4);

        // Bag border
        g.setColor(new Color(2, 132, 199));
        g.setStroke(new BasicStroke(1.4f));
        g.drawRoundRect(bx, by, bw, bh, 6, 6);

        // Measurement ticks
        g.setColor(Color.WHITE);
        g.setStroke(new BasicStroke(1.0f));
        g.drawLine(bx + 3, by + 10, bx + 6, by + 10);
        g.drawLine(bx + 3, by + 13, bx + 5, by + 13);
        g.drawLine(bx + 3, by + 16, bx + 6, by + 16);

        // Bottom tube
        g.setColor(new Color(2, 132, 199));
        g.setStroke(new BasicStroke(1.4f));
        g.drawLine(cx, by + bh, cx, by + bh + 4);
    }

    private void drawHeartPulse(Graphics2D g, int cx, int cy) {
        // Cyan/Blue heart matching reference image
        g.setColor(new Color(2, 132, 199));
        GeneralPath heart = new GeneralPath();
        heart.moveTo(cx, cy + 9);
        heart.curveTo(cx - 12, cy + 3, cx - 14, cy - 8, cx - 6, cy - 8);
        heart.curveTo(cx - 2, cy - 8, cx, cy - 4, cx, cy - 3);
        heart.curveTo(cx, cy - 4, cx + 2, cy - 8, cx + 6, cy - 8);
        heart.curveTo(cx + 14, cy - 8, cx + 12, cy + 3, cx, cy + 9);
        heart.closePath();
        g.fill(heart);

        // White ECG pulse line across heart
        g.setColor(Color.WHITE);
        g.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        GeneralPath ecg = new GeneralPath();
        ecg.moveTo(cx - 9, cy);
        ecg.lineTo(cx - 4, cy);
        ecg.lineTo(cx - 2, cy - 4);
        ecg.lineTo(cx, cy + 4);
        ecg.lineTo(cx + 2, cy - 5);
        ecg.lineTo(cx + 4, cy + 2);
        ecg.lineTo(cx + 5, cy);
        ecg.lineTo(cx + 9, cy);
        g.draw(ecg);
    }

    private void drawSyringe(Graphics2D g, int cx, int cy) {
        Graphics2D sg = (Graphics2D) g.create();
        sg.translate(cx, cy);
        sg.rotate(Math.toRadians(-35));

        // Needle
        sg.setColor(new Color(148, 163, 184));
        sg.setStroke(new BasicStroke(1.2f));
        sg.drawLine(10, 0, 17, 0);

        // Nozzle
        sg.setColor(new Color(2, 132, 199));
        sg.fillRect(8, -2, 2, 4);

        // Barrel body
        sg.setColor(new Color(224, 242, 254));
        sg.fillRect(-8, -4, 16, 8);

        // Fluid inside
        sg.setColor(new Color(56, 189, 248));
        sg.fillRect(-4, -3, 12, 6);

        // Barrel border
        sg.setColor(new Color(2, 132, 199));
        sg.setStroke(new BasicStroke(1.4f));
        sg.drawRect(-8, -4, 16, 8);

        // Ticks
        sg.setColor(new Color(2, 132, 199));
        sg.setStroke(new BasicStroke(1.0f));
        sg.drawLine(-2, -4, -2, -1);
        sg.drawLine(2, -4, 2, -1);
        sg.drawLine(6, -4, 6, -1);

        // Plunger
        sg.setColor(new Color(15, 118, 110));
        sg.setStroke(new BasicStroke(1.8f));
        sg.drawLine(-8, 0, -13, 0);
        sg.drawLine(-13, -3, -13, 3);

        sg.dispose();
    }

    private void drawFirstAidKit(Graphics2D g, int cx, int cy) {
        int kw = 22;
        int kh = 16;
        int kx = cx - kw / 2;
        int ky = cy - kh / 2 + 2;

        // Handle
        g.setColor(new Color(2, 132, 199));
        g.setStroke(new BasicStroke(1.8f));
        g.drawArc(cx - 4, ky - 5, 8, 8, 0, 180);

        // Box body
        g.setColor(new Color(56, 189, 248));
        g.fillRoundRect(kx, ky, kw, kh, 6, 6);
        g.setColor(new Color(2, 132, 199));
        g.setStroke(new BasicStroke(1.5f));
        g.drawRoundRect(kx, ky, kw, kh, 6, 6);

        // Center White Circle
        int cd = 10;
        g.setColor(Color.WHITE);
        g.fillOval(cx - cd / 2, ky + (kh - cd) / 2, cd, cd);

        // Medical Cross inside circle
        g.setColor(new Color(2, 132, 199));
        g.setStroke(new BasicStroke(2.0f, BasicStroke.CAP_SQUARE, BasicStroke.JOIN_MITER));
        int cyc = ky + kh / 2;
        g.drawLine(cx - 3, cyc, cx + 3, cyc);
        g.drawLine(cx, cyc - 3, cx, cyc + 3);
    }

    private void drawLabFlask(Graphics2D g, int cx, int cy) {
        GeneralPath flask = new GeneralPath();
        int fx = cx - 2;
        int fy = cy - 8;
        flask.moveTo(fx - 2, fy);
        flask.lineTo(fx + 2, fy);
        flask.lineTo(fx + 2, fy + 4);
        flask.lineTo(fx + 7, fy + 14);
        flask.curveTo(fx + 7, fy + 16, fx + 5, fy + 17, fx, fy + 17);
        flask.curveTo(fx - 5, fy + 17, fx - 7, fy + 16, fx - 7, fy + 14);
        flask.lineTo(fx - 2, fy + 4);
        flask.closePath();

        g.setColor(new Color(224, 242, 254));
        g.fill(flask);

        // Liquid in flask
        GeneralPath liquid = new GeneralPath();
        liquid.moveTo(fx - 5, fy + 10);
        liquid.curveTo(fx - 2, fy + 9, fx + 2, fy + 11, fx + 5, fy + 10);
        liquid.lineTo(fx + 7, fy + 14);
        liquid.curveTo(fx + 7, fy + 16, fx + 5, fy + 17, fx, fy + 17);
        liquid.curveTo(fx - 5, fy + 17, fx - 7, fy + 16, fx - 7, fy + 14);
        liquid.closePath();
        g.setColor(new Color(13, 148, 136));
        g.fill(liquid);

        // Flask border
        g.setColor(new Color(2, 132, 199));
        g.setStroke(new BasicStroke(1.4f));
        g.draw(flask);

        // Test tube next to flask
        int tx = cx + 8;
        int ty = cy - 8;
        g.setColor(new Color(224, 242, 254));
        g.fillRoundRect(tx - 2, ty, 4, 16, 4, 4);
        g.setColor(new Color(56, 189, 248));
        g.fillRoundRect(tx - 2, ty + 7, 4, 9, 3, 3);
        g.setColor(new Color(2, 132, 199));
        g.setStroke(new BasicStroke(1.3f));
        g.drawRoundRect(tx - 2, ty, 4, 16, 4, 4);
    }

    private void drawClipboard(Graphics2D g, int cx, int cy) {
        int bw = 16;
        int bh = 22;
        int bx = cx - bw / 2 - 2;
        int by = cy - bh / 2 + 1;

        // Clipboard base
        g.setColor(new Color(51, 65, 85));
        g.fillRoundRect(bx, by, bw, bh, 4, 4);

        // Paper sheet
        g.setColor(Color.WHITE);
        g.fillRoundRect(bx + 2, by + 3, bw - 4, bh - 5, 2, 2);

        // Top metal clamp
        g.setColor(new Color(148, 163, 184));
        g.fillRoundRect(cx - 6, by - 2, 8, 4, 2, 2);

        // Prescription checklist lines
        g.setColor(new Color(13, 148, 136));
        g.setStroke(new BasicStroke(1.2f));
        g.drawLine(bx + 4, by + 7, bx + 11, by + 7);
        g.drawLine(bx + 4, by + 10, bx + 11, by + 10);
        g.drawLine(bx + 4, by + 13, bx + 9, by + 13);

        // Medical Pen on side
        int px = cx + 8;
        g.setColor(new Color(2, 132, 199));
        g.fillRect(px, by + 4, 2, 12);
        g.setColor(new Color(148, 163, 184));
        g.drawLine(px + 1, by + 16, px + 1, by + 18);
    }

    private void drawCapsulePill(Graphics2D g, int cx, int cy) {
        Graphics2D pg = (Graphics2D) g.create();
        pg.translate(cx, cy);
        pg.rotate(Math.toRadians(-25));

        int cw = 20;
        int ch = 10;
        int cx0 = -cw / 2;
        int cy0 = -ch / 2;

        // Clip and draw Left Half (Teal)
        Shape origClip = pg.getClip();
        pg.clipRect(cx0, cy0, cw / 2, ch);
        pg.setColor(new Color(13, 148, 136));
        pg.fillRoundRect(cx0, cy0, cw, ch, ch, ch);
        pg.setClip(origClip);

        // Clip and draw Right Half (Soft White/Light Cyan)
        pg.clipRect(cx0 + cw / 2, cy0, cw / 2, ch);
        pg.setColor(new Color(224, 242, 254));
        pg.fillRoundRect(cx0, cy0, cw, ch, ch, ch);
        pg.setClip(origClip);

        // Capsule border
        pg.setColor(new Color(15, 118, 110));
        pg.setStroke(new BasicStroke(1.4f));
        pg.drawRoundRect(cx0, cy0, cw, ch, ch, ch);

        // Center divider line
        pg.drawLine(0, cy0, 0, cy0 + ch);

        // Specular highlight streak
        pg.setColor(new Color(255, 255, 255, 180));
        pg.setStroke(new BasicStroke(1.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        pg.drawLine(cx0 + 3, cy0 + 2, cx0 + cw - 4, cy0 + 2);

        pg.dispose();
    }

    private void drawStethoscope(Graphics2D g, int cx, int cy) {
        g.setColor(new Color(30, 41, 59));
        g.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

        // Binaural tubes (U-shape)
        g.drawArc(cx - 8, cy - 10, 16, 12, 180, 180);

        // Ear tips
        g.setColor(new Color(2, 132, 199));
        g.fillOval(cx - 10, cy - 11, 4, 4);
        g.fillOval(cx + 6, cy - 11, 4, 4);

        // Flexible tube looping down to chest piece
        g.setColor(new Color(30, 41, 59));
        GeneralPath tube = new GeneralPath();
        tube.moveTo(cx, cy - 4);
        tube.curveTo(cx, cy + 3, cx + 5, cy + 5, cx + 5, cy + 8);
        tube.curveTo(cx + 5, cy + 11, cx + 1, cy + 11, cx - 3, cy + 9);
        g.draw(tube);

        // Chest piece / Bell
        g.setColor(new Color(2, 132, 199));
        g.fillOval(cx - 7, cy + 6, 8, 8);
        g.setColor(Color.WHITE);
        g.fillOval(cx - 5, cy + 8, 4, 4);
    }

    private void performLogin() {
        String username = loginUserField.getText().trim();
        char[] passwordChars = loginPassField.getPassword();

        if (username.isEmpty() || passwordChars.length == 0) {
            loginStatusLabel.setForeground(UITheme.DANGER);
            loginStatusLabel.setText("Please enter both username and password.");
            return;
        }

        String rawPassword = new String(passwordChars);
        java.util.Arrays.fill(passwordChars, ' ');

        loginButton.setEnabled(false);
        loginStatusLabel.setForeground(UITheme.PRIMARY);
        loginStatusLabel.setText("Authenticating with database...");

        SwingWorker<Optional<User>, Void> worker = new SwingWorker<>() {
            @Override
            protected Optional<User> doInBackground() throws Exception {
                return authService.login(username, rawPassword);
            }

            @Override
            protected void done() {
                try {
                    Optional<User> result = get();
                    if (result.isPresent()) {
                        loginStatusLabel.setForeground(UITheme.PRIMARY_DARK);
                        loginStatusLabel.setText("Success! Loading application...");
                        openMainFrame(result.get());
                    } else {
                        loginStatusLabel.setForeground(UITheme.DANGER);
                        loginStatusLabel.setText("Invalid credentials. Need an account? Click 'Create Account'.");
                        loginPassField.setText("");
                        loginButton.setEnabled(true);
                    }
                } catch (Exception ex) {
                    loginStatusLabel.setForeground(UITheme.DANGER);
                    String msg = "Database connection error. Verify MySQL is running.";
                    if (ex.getCause() != null && ex.getCause().getMessage() != null) {
                        if (ex.getCause().getMessage().contains("MEDICAL_STORE_DB_PASSWORD")) {
                            msg = "Missing MEDICAL_STORE_DB_PASSWORD environment variable.";
                        }
                    }
                    loginStatusLabel.setText(msg);
                    loginButton.setEnabled(true);
                }
            }
        };
        worker.execute();
    }

    private void performRegister() {
        try {
            String fullName = regFullNameField.getText().trim();
            ValidationUtils.requireNonBlank(fullName, "Full Name");

            String username = regUserField.getText().trim();
            ValidationUtils.requireNonBlank(username, "Username");

            String role = (String) regRoleCombo.getSelectedItem();

            char[] p1Chars = regPassField.getPassword();
            char[] p2Chars = regConfirmPassField.getPassword();

            if (p1Chars.length == 0) {
                throw new IllegalArgumentException("Password cannot be empty.");
            }

            String p1 = new String(p1Chars);
            String p2 = new String(p2Chars);
            java.util.Arrays.fill(p1Chars, ' ');
            java.util.Arrays.fill(p2Chars, ' ');

            if (!p1.equals(p2)) {
                throw new IllegalArgumentException("Passwords do not match. Please re-enter.");
            }

            regSubmitButton.setEnabled(false);
            regStatusLabel.setForeground(UITheme.PRIMARY);
            regStatusLabel.setText("Creating account in MySQL...");

            SwingWorker<Boolean, Void> worker = new SwingWorker<>() {
                @Override
                protected Boolean doInBackground() throws Exception {
                    if (userService.getUserByUsername(username).isPresent()) {
                        throw new IllegalArgumentException("Username '" + username + "' is already registered. Please choose another.");
                    }
                    User newUser = new User(0, username, p1, fullName, role);
                    return userService.addUser(newUser, p1);
                }

                @Override
                protected void done() {
                    try {
                        get();
                        loginUserField.setText(username);
                        loginPassField.setText("");
                        loginPassField.requestFocusInWindow();
                        formCardLayout.show(formCardPanel, "LOGIN");
                        loginStatusLabel.setForeground(UITheme.PRIMARY_DARK);
                        loginStatusLabel.setText("Account created! Enter your password to sign in.");
                        JOptionPane.showMessageDialog(LoginFrame.this,
                                "Account created successfully for '" + username + "'!\nYou can now sign in.",
                                "Registration Success", JOptionPane.INFORMATION_MESSAGE);
                    } catch (Exception ex) {
                        regSubmitButton.setEnabled(true);
                        String msg = ex.getMessage();
                        if (ex.getCause() != null) msg = ex.getCause().getMessage();
                        regStatusLabel.setForeground(UITheme.DANGER);
                        regStatusLabel.setText(msg);
                    }
                }
            };
            worker.execute();

        } catch (IllegalArgumentException ex) {
            regStatusLabel.setForeground(UITheme.DANGER);
            regStatusLabel.setText(ex.getMessage());
        }
    }

    private void openMainFrame(User user) {
        SwingUtilities.invokeLater(() -> {
            MainFrame mainFrame = new MainFrame(user);
            mainFrame.setVisible(true);
            dispose();
        });
    }
}
