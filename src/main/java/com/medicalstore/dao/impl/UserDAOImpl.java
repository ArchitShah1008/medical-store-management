package com.medicalstore.dao.impl;

import com.medicalstore.configuration.DBconnection;
import com.medicalstore.dao.UserDAO;
import com.medicalstore.model.User;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Optional;

public class UserDAOImpl implements UserDAO {

    private static final String INSERT_SQL = """
            INSERT INTO Users (Username, Password, FullName, Role)
            VALUES (?, ?, ?, ?)
            """;

    private static final String UPDATE_SQL = """
            UPDATE Users
            SET Username = ?, Password = ?, FullName = ?, Role = ?
            WHERE UserID = ?
            """;

    private static final String DELETE_SQL =
            "DELETE FROM Users WHERE UserID = ?";

    private static final String SELECT_COLUMNS = """
            SELECT UserID, Username, Password, FullName, Role
            FROM Users
            """;

    private static final String SELECT_BY_ID_SQL =
            SELECT_COLUMNS + " WHERE UserID = ?";

    private static final String SELECT_BY_USERNAME_SQL =
            SELECT_COLUMNS + " WHERE Username = ?";

    private static final String SELECT_ALL_SQL =
            SELECT_COLUMNS + " ORDER BY UserID";

    private static final int HASH_ITERATIONS = 210_000;
    private static final int SALT_LENGTH_BYTES = 16;
    private static final int HASH_LENGTH_BITS = 256;

    private static final String HASH_ALGORITHM = "PBKDF2WithHmacSHA256";
    private static final String HASH_PREFIX = "pbkdf2_sha256";

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    /**
     * Maps a database row to a User object.
     * The password field contains the stored hash, never the raw password.
     */
    private User mapUser(ResultSet rs) throws SQLException {
        return new User(
                rs.getInt("UserID"),
                rs.getString("Username"),
                rs.getString("Password"),
                rs.getString("FullName"),
                rs.getString("Role")
        );
    }

    /**
     * Adds a user and assigns the generated ID.
     * The supplied password is hashed before being stored.
     */
    @Override
    public boolean add(User user) throws SQLException {
        validateUser(user);

        String passwordHash = hashPassword(user.getPassword());

        try (Connection connection = DBconnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     INSERT_SQL, Statement.RETURN_GENERATED_KEYS)) {

            statement.setString(1, user.getUsername().trim());
            statement.setString(2, passwordHash);
            statement.setString(3, user.getFullName().trim());
            statement.setString(4, user.getRole().trim());

            int affectedRows = statement.executeUpdate();

            if (affectedRows != 1) {
                return false;
            }

            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException(
                            "User was inserted, but no generated ID was returned.");
                }

                user.setUserID(keys.getInt(1));
            }

            // Do not leave the raw password in the model after saving.
            user.setPassword(passwordHash);

            return true;
        }
    }

    /**
     * Updates a user.
     * The supplied password is treated as a new raw password and rehashed.
     */
    @Override
    public boolean update(User user) throws SQLException {
        validateUser(user);

        if (user.getUserID() <= 0) {
            throw new IllegalArgumentException(
                    "User ID must be greater than zero.");
        }

        String passwordHash = hashPassword(user.getPassword());

        try (Connection connection = DBconnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(UPDATE_SQL)) {

            statement.setString(1, user.getUsername().trim());
            statement.setString(2, passwordHash);
            statement.setString(3, user.getFullName().trim());
            statement.setString(4, user.getRole().trim());
            statement.setInt(5, user.getUserID());

            int affectedRows = statement.executeUpdate();

            if (affectedRows > 0) {
                user.setPassword(passwordHash);
                return true;
            }

            return false;
        }
    }

    /**
     * Deletes a user by ID.
     * Foreign-key constraints may prevent deletion if the user has
     * associated purchases or sales.
     */
    @Override
    public boolean deleteById(int userID) throws SQLException {
        if (userID <= 0) {
            throw new IllegalArgumentException(
                    "User ID must be greater than zero.");
        }

        try (Connection connection = DBconnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(DELETE_SQL)) {

            statement.setInt(1, userID);

            return statement.executeUpdate() > 0;
        }
    }

    /**
     * Retrieves a user by ID.
     */
    @Override
    public Optional<User> getById(int userID) throws SQLException {
        if (userID <= 0) {
            throw new IllegalArgumentException(
                    "User ID must be greater than zero.");
        }

        try (Connection connection = DBconnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(SELECT_BY_ID_SQL)) {

            statement.setInt(1, userID);

            try (ResultSet rs = statement.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapUser(rs));
                }

                return Optional.empty();
            }
        }
    }

    /**
     * Retrieves a user by username.
     */
    @Override
    public Optional<User> getByUsername(String username)
            throws SQLException {

        if (username == null || username.isBlank()) {
            return Optional.empty();
        }

        try (Connection connection = DBconnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(SELECT_BY_USERNAME_SQL)) {

            statement.setString(1, username.trim());

            try (ResultSet rs = statement.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapUser(rs));
                }

                return Optional.empty();
            }
        }
    }

    /**
     * Retrieves all users in ID order.
     *
     * Note: returned User objects contain password hashes. Callers must
     * never display or log these values.
     */
    @Override
    public List<User> getAll() throws SQLException {
        List<User> users = new ArrayList<>();

        try (Connection connection = DBconnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(SELECT_ALL_SQL);
             ResultSet rs = statement.executeQuery()) {

            while (rs.next()) {
                users.add(mapUser(rs));
            }
        }

        return users;
    }

    /**
     * Authenticates a username and raw password against the stored hash.
     */
    @Override
    public Optional<User> authenticate(
            String username, String password) throws SQLException {

        if (username == null || username.isBlank()
                || password == null) {
            return Optional.empty();
        }

        Optional<User> result = getByUsername(username);

        if (result.isEmpty()) {
            return Optional.empty();
        }

        User user = result.get();
        String storedHash = user.getPassword();

        if (storedHash == null || !verifyPassword(password, storedHash)) {
            return Optional.empty();
        }

        return Optional.of(user);
    }

    /**
     * Validates required user fields.
     */
    private void validateUser(User user) {
        if (user == null) {
            throw new IllegalArgumentException(
                    "User cannot be null.");
        }

        if (user.getUsername() == null
                || user.getUsername().isBlank()) {
            throw new IllegalArgumentException(
                    "Username cannot be null or blank.");
        }

        if (user.getPassword() == null
                || user.getPassword().isEmpty()) {
            throw new IllegalArgumentException(
                    "Password cannot be null or empty.");
        }

        if (user.getFullName() == null
                || user.getFullName().isBlank()) {
            throw new IllegalArgumentException(
                    "Full name cannot be null or blank.");
        }

        if (user.getRole() == null
                || user.getRole().isBlank()) {
            throw new IllegalArgumentException(
                    "Role cannot be null or blank.");
        }
    }

    /**
     * Creates a salted PBKDF2 password hash.
     * Format: algorithm$iterations$salt$hash
     */
    private String hashPassword(String password) throws SQLException {
        byte[] salt = new byte[SALT_LENGTH_BYTES];
        SECURE_RANDOM.nextBytes(salt);

        byte[] hash = deriveHash(password, salt, HASH_ITERATIONS);

        return HASH_PREFIX + "$"
                + HASH_ITERATIONS + "$"
                + Base64.getEncoder().encodeToString(salt) + "$"
                + Base64.getEncoder().encodeToString(hash);
    }

    /**
     * Verifies a password against a stored PBKDF2 hash.
     */
    private boolean verifyPassword(
            String password, String storedHash) throws SQLException {

        String[] parts = storedHash.split("\\$", -1);

        if (parts.length != 4
                || !HASH_PREFIX.equals(parts[0])) {
            return false;
        }

        try {
            int iterations = Integer.parseInt(parts[1]);

            // Reject malformed or unreasonably expensive encoded values.
            if (iterations < 1 || iterations > 1_000_000) {
                return false;
            }

            byte[] salt = Base64.getDecoder().decode(parts[2]);
            byte[] expectedHash = Base64.getDecoder().decode(parts[3]);

            if (salt.length != SALT_LENGTH_BYTES
                    || expectedHash.length != HASH_LENGTH_BITS / 8) {
                return false;
            }

            byte[] actualHash = deriveHash(password, salt, iterations);

            return MessageDigest.isEqual(expectedHash, actualHash);

        } catch (IllegalArgumentException ex) {
            // Invalid iteration value or Base64-encoded data.
            return false;
        }
    }

    /**
     * Derives a PBKDF2-HMAC-SHA256 hash.
     */
    private byte[] deriveHash(
            String password, byte[] salt, int iterations)
            throws SQLException {

        PBEKeySpec spec = new PBEKeySpec(
                password.toCharArray(),
                salt,
                iterations,
                HASH_LENGTH_BITS
        );

        try {
            SecretKeyFactory factory =
                    SecretKeyFactory.getInstance(HASH_ALGORITHM);

            return factory.generateSecret(spec).getEncoded();

        } catch (GeneralSecurityException ex) {
            throw new SQLException(
                    "Could not process password securely.", ex);

        } finally {
            spec.clearPassword();
        }
    }
}
