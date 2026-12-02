package com.medicalstore.ui.dialog;

import com.medicalstore.model.Customer;
import com.medicalstore.model.Medicine;
import com.medicalstore.model.Sale;
import com.medicalstore.model.SaleItem;
import com.medicalstore.service.CustomerService;
import com.medicalstore.service.MedicineService;
import com.medicalstore.service.SalesService;
import com.medicalstore.util.FormatUtils;
import com.medicalstore.util.UITheme;

import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.datatransfer.StringSelection;
import java.math.BigDecimal;
import java.text.MessageFormat;
import java.util.List;
import java.util.Optional;

/**
 * Professional printable medical store receipt / invoice dialog for customers.
 */
public class ReceiptDialog extends JDialog {

    private final Sale sale;
    private final SalesService salesService;
    private final MedicineService medicineService;
    private final CustomerService customerService;
    private final String cashierName;

    private JTextArea receiptArea;

    public ReceiptDialog(Window owner, Sale sale, SalesService salesService,
                         MedicineService medicineService, CustomerService customerService,
                         String cashierName) {
        super(owner, "Sales Invoice Receipt #" + sale.getSaleID(), ModalityType.APPLICATION_MODAL);
        this.sale = sale;
        this.salesService = salesService;
        this.medicineService = medicineService;
        this.customerService = customerService;
        this.cashierName = cashierName != null ? cashierName : "Pharmacy Cashier";

        initUI();
        loadReceiptContent();
    }

    private void initUI() {
        setSize(480, 620);
        setMinimumSize(new Dimension(420, 520));
        setLocationRelativeTo(getOwner());

        JPanel mainPanel = new JPanel(new BorderLayout());
        mainPanel.setBackground(Color.WHITE);

        // Header
        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setBackground(UITheme.BG_MINT);
        headerPanel.setBorder(new CompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UITheme.BORDER_COLOR),
                new EmptyBorder(14, 20, 14, 20)
        ));

        JLabel title = new JLabel("Official Pharmacy Receipt");
        title.setFont(UITheme.FONT_HEADER);
        title.setForeground(UITheme.PRIMARY_DARK);

        JLabel sub = new JLabel("Invoice #" + sale.getSaleID() + " • Completed");
        sub.setFont(UITheme.FONT_SMALL);
        sub.setForeground(UITheme.TEXT_MUTED);

        JPanel titleBlock = new JPanel(new GridLayout(2, 1, 0, 2));
        titleBlock.setOpaque(false);
        titleBlock.add(title);
        titleBlock.add(sub);
        headerPanel.add(titleBlock, BorderLayout.WEST);
        mainPanel.add(headerPanel, BorderLayout.NORTH);

        // Center Receipt View
        receiptArea = new JTextArea();
        receiptArea.setEditable(false);
        receiptArea.setFont(new Font("Consolas", Font.PLAIN, 12));
        receiptArea.setBackground(new Color(254, 254, 250)); // Light receipt paper tint
        receiptArea.setForeground(new Color(30, 41, 59));
        receiptArea.setBorder(new EmptyBorder(16, 20, 16, 20));

        JScrollPane scrollPane = new JScrollPane(receiptArea);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        mainPanel.add(scrollPane, BorderLayout.CENTER);

        // Bottom Actions
        JPanel footerPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 14));
        footerPanel.setBackground(Color.WHITE);
        footerPanel.setBorder(new CompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, UITheme.BORDER_COLOR),
                new EmptyBorder(4, 16, 8, 16)
        ));

        JButton copyButton = UITheme.createSecondaryButton("Copy Text");
        copyButton.addActionListener(e -> {
            Toolkit.getDefaultToolkit().getSystemClipboard().setContents(
                    new StringSelection(receiptArea.getText()), null
            );
            JOptionPane.showMessageDialog(this, "Receipt copied to clipboard!", "Copied", JOptionPane.INFORMATION_MESSAGE);
        });

        JButton printButton = UITheme.createPrimaryButton("Print Receipt");
        printButton.addActionListener(e -> {
            try {
                boolean complete = receiptArea.print(
                        new MessageFormat("Medical Store Management System - Invoice #" + sale.getSaleID()),
                        new MessageFormat("Page {0}"),
                        true,
                        null,
                        null,
                        true
                );
                if (complete) {
                    JOptionPane.showMessageDialog(this, "Printing completed successfully.", "Print Result", JOptionPane.INFORMATION_MESSAGE);
                }
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Print failed: " + ex.getMessage(), "Print Error", JOptionPane.ERROR_MESSAGE);
            }
        });

        JButton closeButton = UITheme.createSecondaryButton("Close");
        closeButton.addActionListener(e -> dispose());

        footerPanel.add(copyButton);
        footerPanel.add(printButton);
        footerPanel.add(closeButton);
        mainPanel.add(footerPanel, BorderLayout.SOUTH);

        setContentPane(mainPanel);
    }

    private void loadReceiptContent() {
        receiptArea.setText("Generating invoice receipt...");
        SwingWorker<String, Void> worker = new SwingWorker<>() {
            @Override
            protected String doInBackground() throws Exception {
                List<SaleItem> items = salesService.getItemsBySaleId(sale.getSaleID());

                String customerName = "Walk-in Retail Customer";
                String customerPhone = "N/A";
                if (sale.getCustomerID() > 0) {
                    Optional<Customer> opt = customerService.getCustomerById(sale.getCustomerID());
                    if (opt.isPresent()) {
                        customerName = opt.get().getCustomerName();
                        if (opt.get().getPhone() != null && !opt.get().getPhone().isBlank()) {
                            customerPhone = opt.get().getPhone();
                        }
                    }
                }

                StringBuilder sb = new StringBuilder();
                sb.append("==================================================\n");
                sb.append("         MEDICAL STORE MANAGEMENT SYSTEM\n");
                sb.append("            Retail Pharmacy & Clinic\n");
                sb.append("    Healthcare Dispensary • Tel: (555) 019-2834\n");
                sb.append("==================================================\n");
                sb.append(String.format("Invoice No: #INV-%05d     Date: %s\n", sale.getSaleID(),
                        sale.getSaleDate() != null ? sale.getSaleDate().toString() : "Today"));
                sb.append(String.format("Customer:   %-18s Phone: %s\n", customerName, customerPhone));
                sb.append(String.format("Dispenser:  %s\n", cashierName));
                sb.append("--------------------------------------------------\n");
                sb.append(String.format("%-20s %4s %9s %11s\n", "Item Name", "Qty", "Price", "Total"));
                sb.append("--------------------------------------------------\n");

                BigDecimal subtotal = BigDecimal.ZERO;
                for (SaleItem item : items) {
                    String medName = "Medicine #" + item.getMedicineID();
                    try {
                        Optional<Medicine> medOpt = medicineService.getMedicineById(item.getMedicineID());
                        if (medOpt.isPresent()) {
                            medName = medOpt.get().getMedicineName();
                            if (medName.length() > 20) {
                                medName = medName.substring(0, 18) + "..";
                            }
                        }
                    } catch (Exception ignored) {
                    }

                    BigDecimal lineTotal = item.getSubtotal() != null ? item.getSubtotal() : BigDecimal.ZERO;
                    subtotal = subtotal.add(lineTotal);
                    sb.append(String.format("%-20s %4d %9s %11s\n",
                            medName,
                            item.getQuantity(),
                            FormatUtils.formatCurrency(item.getSellingPrice()),
                            FormatUtils.formatCurrency(lineTotal)
                    ));
                }

                BigDecimal discount = sale.getDiscount() != null ? sale.getDiscount() : BigDecimal.ZERO;
                BigDecimal netTotal = sale.getTotalAmount() != null ? sale.getTotalAmount() : subtotal.subtract(discount);

                sb.append("--------------------------------------------------\n");
                sb.append(String.format("%-34s %13s\n", "Subtotal:", FormatUtils.formatCurrency(subtotal)));
                if (discount.compareTo(BigDecimal.ZERO) > 0) {
                    sb.append(String.format("%-34s -%12s\n", "Discount:", FormatUtils.formatCurrency(discount)));
                }
                sb.append("==================================================\n");
                sb.append(String.format("%-32s %15s\n", "NET AMOUNT PAID:", FormatUtils.formatCurrency(netTotal)));
                sb.append("==================================================\n");
                sb.append("        Payment Mode: CASH / RETAIL POS\n");
                sb.append("       Thank you for choosing our store!\n");
                sb.append("            Keep Safe • Get Well Soon\n");
                sb.append("==================================================\n");

                return sb.toString();
            }

            @Override
            protected void done() {
                try {
                    receiptArea.setText(get());
                    receiptArea.setCaretPosition(0);
                } catch (Exception e) {
                    receiptArea.setText("Failed to generate receipt: " + e.getMessage());
                }
            }
        };
        worker.execute();
    }
}
