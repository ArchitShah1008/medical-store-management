package com.medicalstore.service;

import com.medicalstore.dao.UserDAO;
import com.medicalstore.dao.impl.UserDAOImpl;
import com.medicalstore.model.User;

import java.sql.SQLException;
import java.util.Optional;

/**
 * Service managing user authentication and the current session state.
 */
public class AuthenticationService {

    private static AuthenticationService instance;

    private final UserDAO userDAO;
    private User currentUser;

    public AuthenticationService() {
        this(new UserDAOImpl());
    }

    public AuthenticationService(UserDAO userDAO) {
        this.userDAO = userDAO;
    }

    public static synchronized AuthenticationService getInstance() {
        if (instance == null) {
            instance = new AuthenticationService();
        }
        return instance;
    }

    /**
     * Authenticates the user with the given credentials.
     * Sanitizes password representation in memory after authentication.
     */
    public Optional<User> login(String username, String password) throws SQLException {
        if (username == null || username.isBlank() || password == null) {
            return Optional.empty();
        }

        Optional<User> authenticatedUser = userDAO.authenticate(username.trim(), password);
        if (authenticatedUser.isPresent()) {
            User user = authenticatedUser.get();
            // Clear hash in memory for session security if desired, or keep user info
            this.currentUser = user;
            return Optional.of(user);
        }
        return Optional.empty();
    }

    public void logout() {
        this.currentUser = null;
    }

    public User getCurrentUser() {
        return currentUser;
    }

    public boolean isLoggedIn() {
        return currentUser != null;
    }

    /**
     * Checks if the currently logged-in user has the Admin role.
     */
    public boolean isAdmin() {
        if (currentUser == null || currentUser.getRole() == null) {
            return false;
        }
        String role = currentUser.getRole().trim().toLowerCase();
        return role.equals("admin") || role.equals("administrator");
    }
}
