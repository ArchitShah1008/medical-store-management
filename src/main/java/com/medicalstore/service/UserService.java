package com.medicalstore.service;

import com.medicalstore.dao.UserDAO;
import com.medicalstore.dao.impl.UserDAOImpl;
import com.medicalstore.model.User;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/**
 * Service managing user administrative tasks, role assignment, and credentials.
 */
public class UserService {

    private final UserDAO userDAO;

    public UserService() {
        this(new UserDAOImpl());
    }

    public UserService(UserDAO userDAO) {
        this.userDAO = userDAO;
    }

    public List<User> getAllUsers() throws SQLException {
        return userDAO.getAll();
    }

    public Optional<User> getUserById(int userID) throws SQLException {
        if (userID <= 0) {
            return Optional.empty();
        }
        return userDAO.getById(userID);
    }

    public Optional<User> getUserByUsername(String username) throws SQLException {
        if (username == null || username.isBlank()) {
            return Optional.empty();
        }
        return userDAO.getByUsername(username.trim());
    }

    public boolean addUser(User user, String rawPassword) throws SQLException {
        if (user == null) {
            throw new IllegalArgumentException("User cannot be null.");
        }
        if (rawPassword == null || rawPassword.trim().isEmpty()) {
            throw new IllegalArgumentException("Password is required.");
        }
        user.setPassword(rawPassword.trim());
        return userDAO.add(user);
    }

    public boolean updateUser(User user, String newRawPassword) throws SQLException {
        if (user == null) {
            throw new IllegalArgumentException("User cannot be null.");
        }
        if (user.getUserID() <= 0) {
            throw new IllegalArgumentException("User ID must be greater than zero.");
        }
        if (newRawPassword == null || newRawPassword.trim().isEmpty()) {
            throw new IllegalArgumentException("A new password or password confirmation is required to update user credentials.");
        }
        user.setPassword(newRawPassword.trim());
        return userDAO.update(user);
    }

    public boolean deleteUser(int userID, int currentLoggedInUserID) throws SQLException {
        if (userID <= 0) {
            throw new IllegalArgumentException("Invalid user ID.");
        }
        if (userID == currentLoggedInUserID) {
            throw new IllegalArgumentException("You cannot delete your own currently logged-in account.");
        }
        try {
            return userDAO.deleteById(userID);
        } catch (SQLException ex) {
            if ("23000".equals(ex.getSQLState()) || ex.getErrorCode() == 1451) {
                throw new SQLException("Cannot delete this user because they have recorded purchase or sale transactions in the system.", ex);
            }
            throw ex;
        }
    }
}
