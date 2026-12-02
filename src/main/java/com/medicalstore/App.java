package com.medicalstore;

import com.medicalstore.ui.LoginFrame;

import javax.swing.*;

/**
 * Main application entry point for the Medical Store Management System.
 */
public class App {

    public static void main(String[] args) {
        // Run UI creation on the Swing Event Dispatch Thread (EDT)
        SwingUtilities.invokeLater(() -> {
            try {
                // Set system look and feel for modern native appearance
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
                // Fallback to default look and feel gracefully
            }

            // Check if the required environment variable is present
            String dbPassword = System.getenv("MEDICAL_STORE_DB_PASSWORD");
            if (dbPassword == null || dbPassword.isBlank()) {
                JOptionPane.showMessageDialog(
                        null,
                        "Notice: The environment variable 'MEDICAL_STORE_DB_PASSWORD' is not set.\n\n"
                                + "Database operations require MySQL connection credentials.\n"
                                + "In PowerShell, you can set it using:\n"
                                + "  $env:MEDICAL_STORE_DB_PASSWORD = 'your_mysql_password'\n\n"
                                + "You may proceed to explore the login interface.",
                        "Database Configuration Notice",
                        JOptionPane.INFORMATION_MESSAGE
                );
            }

            LoginFrame loginFrame = new LoginFrame();
            loginFrame.setVisible(true);
        });
    }
}
