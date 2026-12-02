package com.medicalstore.util;

import com.medicalstore.dao.impl.UserDAOImpl;
import com.medicalstore.model.User;

import java.lang.reflect.Method;
import java.util.Optional;

/**
 * Utility to seed the initial Administrator account into MySQL,
 * or print the exact cryptographically valid SQL INSERT statement.
 */
public class SeedAdmin {

    public static void main(String[] args) {
        String username = "admin";
        String password = args.length > 0 ? args[0] : "admin123";

        System.out.println("==================================================");
        System.out.println("MEDICAL STORE MANAGEMENT SYSTEM - ADMIN SEEDER");
        System.out.println("==================================================");

        UserDAOImpl userDAO = new UserDAOImpl();

        // 1. Generate real cryptographic PBKDF2 hash using UserDAOImpl
        try {
            Method hashMethod = UserDAOImpl.class.getDeclaredMethod("hashPassword", String.class);
            hashMethod.setAccessible(true);
            String hash = (String) hashMethod.invoke(userDAO, password);

            System.out.println("\nGenerated PBKDF2 Hash for '" + password + "':");
            System.out.println(hash);

            System.out.println("\n--- OPTION A: RUN THIS SQL IN MYSQL WORKBENCH / CLIENT ---");
            System.out.println("USE medical_store_management_system;");
            System.out.println("DELETE FROM Users WHERE Username = '" + username + "';");
            System.out.println("INSERT INTO Users (Username, Password, FullName, Role)");
            System.out.println("VALUES ('" + username + "', '" + hash + "', 'System Administrator', 'Admin');\n");

            // 2. Attempt direct insertion if database credentials are present in this terminal
            System.out.println("--- OPTION B: ATTEMPTING DIRECT INSERTION VIA JDBC ---");
            try {
                Optional<User> existing = userDAO.getByUsername(username);
                if (existing.isPresent()) {
                    System.out.println("User 'admin' already exists. Updating password...");
                    User u = existing.get();
                    u.setPassword(password);
                    userDAO.update(u);
                    System.out.println("SUCCESS: Admin user password updated to '" + password + "'!");
                } else {
                    User newUser = new User(0, username, password, "System Administrator", "Admin");
                    boolean added = userDAO.add(newUser);
                    if (added) {
                        System.out.println("SUCCESS: Admin user created directly in MySQL database!");
                        System.out.println("UserID: " + newUser.getUserID());
                    }
                }
            } catch (Exception dbEx) {
                System.out.println("Notice: Could not insert directly via JDBC: " + dbEx.getMessage());
                System.out.println("Use Option A above to execute the SQL query in your MySQL client.");
            }

            System.out.println("\nLogin credentials for Medical Store UI:");
            System.out.println("Username: " + username);
            System.out.println("Password: " + password);
            System.out.println("==================================================");

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
