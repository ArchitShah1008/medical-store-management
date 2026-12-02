package com.medicalstore.util;

import javax.swing.*;
import javax.swing.border.Border;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/**
 * Modern visual design theme for the Medical Store Management System.
 * Clean white canvas with professional medical green accents,
 * high-contrast typography, and custom-painted UI components.
 */
public final class UITheme {

    // Medical Store Theme Colors
    public static final Color PRIMARY = new Color(13, 148, 136);         // Medical Teal/Emerald (#0D9488)
    public static final Color PRIMARY_HOVER = new Color(15, 118, 110);   // Darker Teal (#0F766E)
    public static final Color PRIMARY_DARK = new Color(17, 94, 89);      // Deep Teal (#115E59)
    public static final Color PRIMARY_LIGHT = new Color(204, 251, 241);  // Mint Soft Tint (#CCFBF1)

    public static final Color ACCENT_GREEN = new Color(16, 185, 129);    // Pharmacy Green (#10B981)
    public static final Color ACCENT_GREEN_DARK = new Color(5, 150, 105);// (#059669)

    public static final Color BG_LIGHT = new Color(248, 250, 252);       // Clean Off-White Canvas (#F8FAFC)
    public static final Color BG_MINT = new Color(240, 253, 250);        // Soft Medical Canvas (#F0FDFA)
    public static final Color CARD_BG = Color.WHITE;
    public static final Color NAVBAR_BG = Color.WHITE;
    public static final Color BORDER_COLOR = new Color(226, 232, 240);   // Border Divider Gray (#E2E8F0)
    public static final Color BORDER_ACTIVE = new Color(153, 246, 228);  // Active Border (#99F6E8)

    public static final Color SECONDARY = new Color(71, 85, 105);        // Slate Gray (#475569)
    public static final Color SECONDARY_HOVER = new Color(51, 65, 85);
    public static final Color SUCCESS = new Color(16, 185, 129);         // Success Green (#10B981)
    public static final Color DANGER = new Color(225, 29, 72);           // Rose Red (#E11D48)
    public static final Color DANGER_HOVER = new Color(190, 18, 60);
    public static final Color WARNING = new Color(217, 119, 6);          // Amber (#D97706)

    public static final Color TEXT_PRIMARY = new Color(15, 23, 42);      // Deep Charcoal Slate (#0F172A)
    public static final Color TEXT_MUTED = new Color(100, 116, 139);     // Slate Muted (#64748B)
    public static final Color TEXT_LIGHT = Color.WHITE;
    public static final Color ROW_ALT = new Color(248, 250, 252);

    // Typography
    public static final Font FONT_TITLE_LARGE = new Font("Segoe UI", Font.BOLD, 26);
    public static final Font FONT_TITLE = new Font("Segoe UI", Font.BOLD, 20);
    public static final Font FONT_METRIC = new Font("Segoe UI", Font.BOLD, 22);
    public static final Font FONT_HEADER = new Font("Segoe UI", Font.BOLD, 15);
    public static final Font FONT_SUBHEADER = new Font("Segoe UI", Font.BOLD, 13);
    public static final Font FONT_REGULAR = new Font("Segoe UI", Font.PLAIN, 13);
    public static final Font FONT_SMALL = new Font("Segoe UI", Font.PLAIN, 11);
    public static final Font FONT_BUTTON = new Font("Segoe UI", Font.BOLD, 13);

    private UITheme() {
    }

    /**
     * Custom-painted button component ensuring 100% color fidelity and contrast.
     */
    public static class MedicalButton extends JButton {
        private final Color normalBg;
        private final Color hoverBg;
        private final Color normalFg;
        private final Color borderColor;
        private boolean isHovered = false;

        public MedicalButton(String text, Color bg, Color hoverBg, Color fg, Color border) {
            super(text);
            this.normalBg = bg;
            this.hoverBg = hoverBg;
            this.normalFg = fg;
            this.borderColor = border;

            setFont(FONT_BUTTON);
            setFocusPainted(false);
            setBorderPainted(false);
            setContentAreaFilled(false);
            setOpaque(false);
            setCursor(new Cursor(Cursor.HAND_CURSOR));

            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    if (isEnabled()) {
                        isHovered = true;
                        repaint();
                    }
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    isHovered = false;
                    repaint();
                }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_LCD_HRGB);

            int width = getWidth();
            int height = getHeight();

            Color currentBg = !isEnabled() ? new Color(226, 232, 240) : (isHovered ? hoverBg : normalBg);
            Color currentFg = !isEnabled() ? new Color(148, 163, 184) : normalFg;

            g2.setColor(currentBg);
            g2.fillRoundRect(0, 0, width, height, 8, 8);

            if (borderColor != null && isEnabled()) {
                g2.setColor(borderColor);
                g2.drawRoundRect(0, 0, width - 1, height - 1, 8, 8);
            }

            FontMetrics fm = g2.getFontMetrics(getFont());
            Rectangle stringBounds = fm.getStringBounds(getText(), g2).getBounds();
            int textX = (width - stringBounds.width) / 2;
            int textY = (height - stringBounds.height) / 2 + fm.getAscent();

            g2.setFont(getFont());
            g2.setColor(currentFg);
            g2.drawString(getText(), textX, textY);

            g2.dispose();
        }
    }

    public static JButton createPrimaryButton(String text) {
        JButton btn = new MedicalButton(text, PRIMARY, PRIMARY_HOVER, TEXT_LIGHT, null);
        btn.setPreferredSize(new Dimension(btn.getPreferredSize().width + 28, 40));
        return btn;
    }

    public static JButton createSecondaryButton(String text) {
        JButton btn = new MedicalButton(text, Color.WHITE, new Color(241, 245, 249), TEXT_PRIMARY, BORDER_COLOR);
        btn.setPreferredSize(new Dimension(btn.getPreferredSize().width + 24, 40));
        return btn;
    }

    public static JButton createDangerButton(String text) {
        JButton btn = new MedicalButton(text, DANGER, DANGER_HOVER, TEXT_LIGHT, null);
        btn.setPreferredSize(new Dimension(btn.getPreferredSize().width + 24, 40));
        return btn;
    }

    public static void styleTextField(JTextField textField) {
        textField.setFont(FONT_REGULAR);
        textField.setForeground(TEXT_PRIMARY);
        textField.setCaretColor(TEXT_PRIMARY);
        textField.setBackground(Color.WHITE);
        Border line = new LineBorder(BORDER_COLOR, 1, true);
        Border margin = new EmptyBorder(8, 12, 8, 12);
        textField.setBorder(new CompoundBorder(line, margin));
    }

    public static void styleTable(JTable table) {
        table.setFont(FONT_REGULAR);
        table.setForeground(TEXT_PRIMARY);
        table.setBackground(Color.WHITE);
        table.setRowHeight(36);
        table.setGridColor(new Color(241, 245, 249));
        table.setShowVerticalLines(false);
        table.setShowHorizontalLines(true);
        table.setSelectionBackground(new Color(204, 251, 241)); // Soft teal/mint highlight
        table.setSelectionForeground(TEXT_PRIMARY);
        table.setFillsViewportHeight(true);

        JTableHeader header = table.getTableHeader();
        header.setFont(FONT_SUBHEADER);
        header.setBackground(new Color(240, 253, 250)); // Soft clean teal header
        header.setForeground(PRIMARY_DARK);
        header.setPreferredSize(new Dimension(0, 40));
        header.setReorderingAllowed(false);
        ((DefaultTableCellRenderer) header.getDefaultRenderer()).setHorizontalAlignment(JLabel.LEFT);
    }

    public static JPanel createCardPanel() {
        JPanel card = new JPanel();
        card.setBackground(CARD_BG);
        card.setBorder(new CompoundBorder(
                new LineBorder(BORDER_COLOR, 1, true),
                new EmptyBorder(18, 20, 18, 20)
        ));
        return card;
    }
}
