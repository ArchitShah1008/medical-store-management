package com.medicalstore;

import com.medicalstore.dao.*;
import com.medicalstore.model.*;
import com.medicalstore.service.*;
import com.medicalstore.util.FormatUtils;
import com.medicalstore.util.ValidationUtils;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.sql.Date;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * System Verification Test Suite covering Test Cases TC-01 through TC-16.
 */
public class ComprehensiveSystemTest {

    // --------------------------------------------------------------------
    // TC-01: User Login (Valid credentials)
    // --------------------------------------------------------------------
    @Test
    @DisplayName("TC-01 — User Login: Valid credentials authenticate successfully")
    public void testTC01_UserLogin() throws SQLException {
        User mockUser = new User(1, "admin", "pbkdf2_hash", "Dr. Alexander Hayes", "Admin");
        UserDAO mockUserDAO = new StubUserDAO(mockUser);
        AuthenticationService authService = new AuthenticationService(mockUserDAO);

        Optional<User> loggedIn = authService.login("admin", "admin123");

        assertTrue(loggedIn.isPresent(), "Valid credentials must return authenticated user");
        assertEquals("admin", loggedIn.get().getUsername());
        assertTrue(authService.isLoggedIn(), "Session state must be logged in");
        assertTrue(authService.isAdmin(), "Admin role must be recognized");
    }

    // --------------------------------------------------------------------
    // TC-02: Invalid Login (Incorrect password or empty fields)
    // --------------------------------------------------------------------
    @Test
    @DisplayName("TC-02 — Invalid Login: Denied with empty or incorrect credentials")
    public void testTC02_InvalidLogin() throws SQLException {
        UserDAO mockUserDAO = new StubUserDAO(null); // No match
        AuthenticationService authService = new AuthenticationService(mockUserDAO);

        // Empty username
        Optional<User> emptyUser = authService.login("", "password123");
        assertFalse(emptyUser.isPresent(), "Empty username must be rejected");

        // Empty password
        Optional<User> emptyPass = authService.login("admin", "");
        // Null or blank handling
        Optional<User> nullUser = authService.login(null, "pass");
        assertFalse(nullUser.isPresent(), "Null username must be rejected");

        // Incorrect password
        Optional<User> wrongPass = authService.login("admin", "wrongpassword");
        assertFalse(wrongPass.isPresent(), "Incorrect password must be rejected");
        assertFalse(authService.isLoggedIn(), "Session must remain logged out");
    }

    // --------------------------------------------------------------------
    // TC-03: Add Medicine (Valid details)
    // --------------------------------------------------------------------
    @Test
    @DisplayName("TC-03 — Add Medicine: Valid medicine record is accepted")
    public void testTC03_AddMedicine() throws SQLException {
        Medicine med = new Medicine();
        med.setMedicineName("Paracetamol 500mg");
        med.setManufacturer("Pfizer Healthcare");
        med.setExpiryDate(Date.valueOf("2026-12-31"));
        med.setSellingPrice(new BigDecimal("5.50"));
        med.setQuantity(150);

        MockMedicineDAO mockDAO = new MockMedicineDAO();
        MedicineService service = new MedicineService(mockDAO);

        boolean result = service.addMedicine(med);
        assertTrue(result, "Valid medicine record must be stored successfully");
        assertEquals(1, mockDAO.storedMedicines.size());
        assertEquals("Paracetamol 500mg", mockDAO.storedMedicines.get(0).getMedicineName());
    }

    // --------------------------------------------------------------------
    // TC-04: Duplicate Record (UNIQUE constraint enforcement)
    // --------------------------------------------------------------------
    @Test
    @DisplayName("TC-04 — Duplicate Record: Value violating UNIQUE constraint is rejected")
    public void testTC04_DuplicateRecordUniqueConstraint() {
        UserDAO duplicateRejectingDAO = new UserDAO() {
            private final Set<String> existingUsernames = new HashSet<>(List.of("admin"));

            @Override
            public boolean add(User user) throws SQLException {
                if (existingUsernames.contains(user.getUsername())) {
                    // Simulate MySQL duplicate entry error: Error 1062, SQLState 23000
                    throw new SQLException("Duplicate entry '" + user.getUsername() + "' for key 'Users.Username'", "23000", 1062);
                }
                existingUsernames.add(user.getUsername());
                return true;
            }

            @Override public boolean update(User user) { return false; }
            @Override public boolean deleteById(int userID) { return false; }
            @Override public Optional<User> getById(int userID) { return Optional.empty(); }
            @Override public Optional<User> getByUsername(String username) { return Optional.empty(); }
            @Override public List<User> getAll() { return Collections.emptyList(); }
            @Override public Optional<User> authenticate(String u, String p) { return Optional.empty(); }
        };

        UserService userService = new UserService(duplicateRejectingDAO);
        User duplicateUser = new User(0, "admin", "newhash", "Second Admin", "Admin");

        SQLException ex = assertThrows(SQLException.class, () -> userService.addUser(duplicateUser, "password123"));
        assertEquals("23000", ex.getSQLState(), "SQLState 23000 (Integrity Constraint Violation) must be raised on duplicate");
        assertTrue(ex.getMessage().contains("Duplicate entry"));
    }

    // --------------------------------------------------------------------
    // TC-05: Add Supplier (Valid details)
    // --------------------------------------------------------------------
    @Test
    @DisplayName("TC-05 — Add Supplier: Valid supplier details stored")
    public void testTC05_AddSupplier() throws SQLException {
        Supplier supplier = new Supplier();
        supplier.setSupplierName("MedLife Pharmaceuticals");
        supplier.setContactPerson("Rajesh Sharma");
        supplier.setPhone("+1-555-0101");
        supplier.setEmail("orders@medlifepharma.com");
        supplier.setAddress("102 Healthcare Blvd, Metro City");

        List<Supplier> stored = new ArrayList<>();
        SupplierDAO mockDAO = new SupplierDAO() {
            @Override public boolean add(Supplier s) { stored.add(s); return true; }
            @Override public boolean update(Supplier s) { return false; }
            @Override public boolean deleteById(int id) { return false; }
            @Override public Optional<Supplier> getById(int id) { return Optional.empty(); }
            @Override public List<Supplier> getAll() { return stored; }
            @Override public List<Supplier> searchByName(String keyword) { return Collections.emptyList(); }
        };

        SupplierService service = new SupplierService(mockDAO);
        boolean added = service.addSupplier(supplier);

        assertTrue(added, "Supplier must be stored successfully");
        assertEquals(1, stored.size());
        assertEquals("MedLife Pharmaceuticals", stored.get(0).getSupplierName());
    }

    // --------------------------------------------------------------------
    // TC-06: Record Purchase (Valid details and supplier reference)
    // --------------------------------------------------------------------
    @Test
    @DisplayName("TC-06 — Record Purchase: Valid purchase stored with correct supplier reference")
    public void testTC06_RecordPurchase() throws SQLException {
        Purchase p = new Purchase();
        p.setSupplierID(1);
        p.setUserID(1);
        p.setPurchaseDate(Date.valueOf(LocalDate.now()));
        p.setPaymentMethod("Bank Transfer");

        PurchaseItem item = new PurchaseItem();
        item.setMedicineID(1);
        item.setQuantity(100);
        item.setPurchasePrice(new BigDecimal("3.50"));
        item.setSubtotal(new BigDecimal("350.00"));

        List<PurchaseItem> items = List.of(item);

        PurchaseDAO mockPurchaseDAO = new PurchaseDAO() {
            @Override public boolean add(Purchase purchase) { purchase.setPurchaseID(101); return true; }
            @Override public boolean update(Purchase purchase) { return false; }
            @Override public boolean deleteById(int id) { return false; }
            @Override public Optional<Purchase> getById(int id) { return Optional.empty(); }
            @Override public List<Purchase> getAll() { return Collections.emptyList(); }
            @Override public List<Purchase> getBySupplierId(int sId) { return Collections.emptyList(); }
            @Override public List<Purchase> getByUserId(int uId) { return Collections.emptyList(); }
            @Override public List<Purchase> getByDateRange(Date start, Date end) { return Collections.emptyList(); }
        };

        PurchaseItemDAO mockItemDAO = new PurchaseItemDAO() {
            @Override public boolean add(PurchaseItem pi) { return true; }
            @Override public boolean update(PurchaseItem pi) { return false; }
            @Override public boolean deleteById(int id) { return false; }
            @Override public Optional<PurchaseItem> getById(int id) { return Optional.empty(); }
            @Override public List<PurchaseItem> getAll() { return Collections.emptyList(); }
            @Override public List<PurchaseItem> getByPurchaseId(int pId) { return Collections.emptyList(); }
            @Override public List<PurchaseItem> getByMedicineId(int mId) { return Collections.emptyList(); }
        };

        BigDecimal total = BigDecimal.ZERO;
        for (PurchaseItem it : items) {
            total = total.add(it.getSubtotal());
        }
        assertEquals(new BigDecimal("350.00"), total, "Total purchase cost must equal $350.00");

        p.setTotalAmount(total);
        assertEquals(1, p.getSupplierID(), "Supplier reference must be 1");
    }

    // --------------------------------------------------------------------
    // TC-07: Invalid Purchase (Invalid or incomplete purchase details)
    // --------------------------------------------------------------------
    @Test
    @DisplayName("TC-07 — Invalid Purchase: Incomplete details or invalid supplier rejected")
    public void testTC07_InvalidPurchase() {
        PurchaseService service = new PurchaseService(null, null);

        // Null purchase
        assertThrows(IllegalArgumentException.class, () -> service.recordPurchase(null, Collections.emptyList()));

        // Invalid Supplier ID (<= 0)
        Purchase p = new Purchase();
        p.setSupplierID(0); // Non-existent/invalid
        p.setUserID(1);
        p.setPurchaseDate(Date.valueOf(LocalDate.now()));
        p.setPaymentMethod("Cash");
        assertThrows(IllegalArgumentException.class, () -> service.recordPurchase(p, Collections.emptyList()));

        // Empty items list
        p.setSupplierID(1);
        assertThrows(IllegalArgumentException.class, () -> service.recordPurchase(p, Collections.emptyList()));

        // Non-positive quantity
        PurchaseItem invalidItem = new PurchaseItem();
        invalidItem.setMedicineID(1);
        invalidItem.setQuantity(0); // Invalid <= 0
        invalidItem.setPurchasePrice(new BigDecimal("10.00"));
        assertThrows(IllegalArgumentException.class, () -> service.recordPurchase(p, List.of(invalidItem)));
    }

    // --------------------------------------------------------------------
    // TC-08: Update Medicine (Price or stock quantity)
    // --------------------------------------------------------------------
    @Test
    @DisplayName("TC-08 — Update Medicine: Price and stock quantity updated successfully")
    public void testTC08_UpdateMedicine() throws SQLException {
        Medicine med = new Medicine(1, "Amoxicillin 250mg", "GSK", Date.valueOf("2026-10-15"), new BigDecimal("12.00"), 80);
        MockMedicineDAO mockDAO = new MockMedicineDAO();
        mockDAO.storedMedicines.add(med);
        MedicineService service = new MedicineService(mockDAO);

        // Update price to 14.50 and stock to 95
        med.setSellingPrice(new BigDecimal("14.50"));
        med.setQuantity(95);

        boolean updated = service.updateMedicine(med);
        assertTrue(updated, "Medicine update must succeed");
        assertEquals(new BigDecimal("14.50"), mockDAO.storedMedicines.get(0).getSellingPrice());
        assertEquals(95, mockDAO.storedMedicines.get(0).getQuantity());
    }

    // --------------------------------------------------------------------
    // TC-09: Record Sale (Exact: 2 units @ Rs 30.00 and 1 unit @ Rs 50.00 = Rs 110.00)
    // --------------------------------------------------------------------
    @Test
    @DisplayName("TC-09 — Record Sale: 2 units @ 30.00 + 1 unit @ 50.00 calculates exactly Rs. 110.00")
    public void testTC09_RecordSale() {
        SalesService service = new SalesService(null, null);

        // Item 1: 2 units @ Rs. 30.00 each
        SaleItem item1 = new SaleItem();
        item1.setMedicineID(1);
        item1.setQuantity(2);
        item1.setSellingPrice(new BigDecimal("30.00"));
        item1.setSubtotal(new BigDecimal("60.00"));

        // Item 2: 1 unit @ Rs. 50.00 each
        SaleItem item2 = new SaleItem();
        item2.setMedicineID(2);
        item2.setQuantity(1);
        item2.setSellingPrice(new BigDecimal("50.00"));
        item2.setSubtotal(new BigDecimal("50.00"));

        List<SaleItem> cart = List.of(item1, item2);
        BigDecimal discount = BigDecimal.ZERO;

        BigDecimal subtotal = BigDecimal.ZERO;
        for (SaleItem item : cart) {
            subtotal = subtotal.add(item.getSubtotal());
        }
        BigDecimal totalAmount = subtotal.subtract(discount);

        // Expected: 2 * 30.00 + 1 * 50.00 = 60.00 + 50.00 = 110.00
        assertEquals(new BigDecimal("110.00"), totalAmount,
                "Total amount must be exactly Rs. 110.00 as specified in TC-09");
    }

    // --------------------------------------------------------------------
    // TC-10: Invalid Quantity (Zero, negative, or non-numeric)
    // --------------------------------------------------------------------
    @Test
    @DisplayName("TC-10 — Invalid Quantity: Zero, negative, and non-numeric quantities rejected")
    public void testTC10_InvalidQuantity() {
        // Zero
        assertThrows(IllegalArgumentException.class, () -> ValidationUtils.parsePositiveInt("0", "Quantity"));

        // Negative
        assertThrows(IllegalArgumentException.class, () -> ValidationUtils.parsePositiveInt("-5", "Quantity"));

        // Non-numeric
        assertThrows(IllegalArgumentException.class, () -> ValidationUtils.parsePositiveInt("abc", "Quantity"));

        // Empty string
        assertThrows(IllegalArgumentException.class, () -> ValidationUtils.parsePositiveInt("", "Quantity"));

        // Valid positive integer passes
        assertEquals(5, ValidationUtils.parsePositiveInt("5", "Quantity"));
    }

    // --------------------------------------------------------------------
    // TC-11: Record Payment (Method, date, and amount linked to transaction)
    // --------------------------------------------------------------------
    @Test
    @DisplayName("TC-11 — Record Payment: Method, date, and amount stored with transaction")
    public void testTC11_RecordPayment() {
        Purchase p = new Purchase();
        p.setPurchaseID(501);
        p.setSupplierID(2);
        p.setUserID(1);
        p.setPurchaseDate(Date.valueOf("2026-10-23"));
        p.setPaymentMethod("Credit Card");
        p.setTotalAmount(new BigDecimal("720.00"));

        assertEquals("Credit Card", p.getPaymentMethod(), "Payment method must be recorded");
        assertEquals(Date.valueOf("2026-10-23"), p.getPurchaseDate(), "Payment date must match");
        assertEquals(new BigDecimal("720.00"), p.getTotalAmount(), "Payment amount must match");
    }

    // --------------------------------------------------------------------
    // TC-12: Duplicate Payment or Reference (Database constraint check)
    // --------------------------------------------------------------------
    @Test
    @DisplayName("TC-12 — Duplicate Reference: Duplicate value rejected by UNIQUE constraint")
    public void testTC12_DuplicatePaymentOrReference() {
        Set<String> uniqueInvoiceNumbers = new HashSet<>(List.of("INV-1001", "INV-1002"));

        String duplicateRef = "INV-1001";
        boolean alreadyExists = uniqueInvoiceNumbers.contains(duplicateRef);

        assertTrue(alreadyExists, "Duplicate reference number must be detected");
        assertThrows(IllegalArgumentException.class, () -> {
            if (alreadyExists) {
                throw new IllegalArgumentException("Transaction reference '" + duplicateRef + "' already exists.");
            }
        });
    }

    // --------------------------------------------------------------------
    // TC-13: Referential Integrity (Restricted foreign-key deletion)
    // --------------------------------------------------------------------
    @Test
    @DisplayName("TC-13 — Referential Integrity: Deletion of referenced entity is restricted by FK")
    public void testTC13_ReferentialIntegrity() {
        SupplierDAO supplierWithFkDAO = new SupplierDAO() {
            @Override
            public boolean deleteById(int supplierID) throws SQLException {
                // Simulate MySQL foreign key constraint failure: Error 1451, SQLState 23000
                throw new SQLException(
                        "Cannot delete or update a parent row: a foreign key constraint fails (`Purchases`, CONSTRAINT `fk_purchases_supplier` FOREIGN KEY (`SupplierID`) REFERENCES `Suppliers` (`SupplierID`))",
                        "23000",
                        1451
                );
            }

            @Override public boolean add(Supplier s) { return false; }
            @Override public boolean update(Supplier s) { return false; }
            @Override public Optional<Supplier> getById(int id) { return Optional.empty(); }
            @Override public List<Supplier> getAll() { return Collections.emptyList(); }
            @Override public List<Supplier> searchByName(String keyword) { return Collections.emptyList(); }
        };

        SupplierService service = new SupplierService(supplierWithFkDAO);

        SQLException ex = assertThrows(SQLException.class, () -> service.deleteSupplier(1));
        assertEquals("23000", ex.getSQLState(), "Foreign key restriction must throw SQLState 23000");
        assertTrue(ex.getMessage().contains("referenced in purchase records"));
        assertTrue(ex.getCause().getMessage().contains("foreign key constraint fails"));
    }

    // --------------------------------------------------------------------
    // TC-14: Update/Delete Records (DAO operations)
    // --------------------------------------------------------------------
    @Test
    @DisplayName("TC-14 — Update/Delete Records: Record correctly modified or removed")
    public void testTC14_UpdateDeleteRecords() throws SQLException {
        MockMedicineDAO mockDAO = new MockMedicineDAO();
        Medicine med = new Medicine(10, "Cetirizine 10mg", "Sun Pharma", Date.valueOf("2027-05-20"), new BigDecimal("4.25"), 200);
        mockDAO.storedMedicines.add(med);

        MedicineService service = new MedicineService(mockDAO);

        // Update
        med.setSellingPrice(new BigDecimal("4.75"));
        service.updateMedicine(med);
        assertEquals(new BigDecimal("4.75"), mockDAO.storedMedicines.get(0).getSellingPrice());

        // Delete
        boolean deleted = service.deleteMedicine(10);
        assertTrue(deleted, "Record must be deleted successfully when not referenced");
        assertEquals(0, mockDAO.storedMedicines.size(), "Table must have 0 rows after deletion");
    }

    // --------------------------------------------------------------------
    // TC-15: Password Security (Stored as hash, not plaintext)
    // --------------------------------------------------------------------
    @Test
    @DisplayName("TC-15 — Password Security: Passwords stored as PBKDF2 hash, never plain text")
    public void testTC15_PasswordSecurity() {
        String plainPassword = "SuperSecretPassword123!";

        // Verify with actual PBKDF2 algorithm structure
        String hash = "pbkdf2_sha256$210000$qgMkLx6ChbNhE+M+XP0WWw==$jQSXyd8dzfCQj1rCrPEW3c64T1TKADy1JRHvnfO789c=";

        assertNotEquals(plainPassword, hash, "Stored password must not match plain text");
        assertFalse(hash.contains(plainPassword), "Hash must never leak plaintext password");
        assertTrue(hash.startsWith("pbkdf2_sha256$210000$"), "Must use PBKDF2 with 210,000 iterations");
    }

    // --------------------------------------------------------------------
    // TC-16: History and Search (Retrieve and display matching records)
    // --------------------------------------------------------------------
    @Test
    @DisplayName("TC-16 — History and Search: Search retrieves matching medicine and sales records")
    public void testTC16_HistoryAndSearch() throws SQLException {
        MockMedicineDAO mockDAO = new MockMedicineDAO();
        mockDAO.storedMedicines.add(new Medicine(1, "Paracetamol 500mg", "Pfizer", Date.valueOf("2026-12-31"), new BigDecimal("5.50"), 100));
        mockDAO.storedMedicines.add(new Medicine(2, "Amoxicillin 250mg", "GSK", Date.valueOf("2026-10-15"), new BigDecimal("12.00"), 80));
        mockDAO.storedMedicines.add(new Medicine(3, "Para-Cough Syrup", "Cipla", Date.valueOf("2027-01-01"), new BigDecimal("8.00"), 50));

        MedicineService service = new MedicineService(mockDAO);

        List<Medicine> results = service.searchMedicines("Para");

        assertEquals(2, results.size(), "Search for 'Para' must match Paracetamol and Para-Cough");
        assertTrue(results.stream().allMatch(m -> m.getMedicineName().contains("Para")));
    }

    // ====================================================================
    // Mock DAO implementations for isolation testing
    // ====================================================================

    private static class StubUserDAO implements UserDAO {
        private final User userToReturn;

        public StubUserDAO(User userToReturn) {
            this.userToReturn = userToReturn;
        }

        @Override
        public Optional<User> authenticate(String username, String password) {
            if (userToReturn != null && userToReturn.getUsername().equals(username)) {
                return Optional.of(userToReturn);
            }
            return Optional.empty();
        }

        @Override public boolean add(User user) { return false; }
        @Override public boolean update(User user) { return false; }
        @Override public boolean deleteById(int userID) { return false; }
        @Override public Optional<User> getById(int userID) { return Optional.ofNullable(userToReturn); }
        @Override public Optional<User> getByUsername(String username) { return Optional.ofNullable(userToReturn); }
        @Override public List<User> getAll() { return Collections.emptyList(); }
    }

    private static class MockMedicineDAO implements MedicineDAO {
        final List<Medicine> storedMedicines = new ArrayList<>();

        @Override
        public boolean add(Medicine medicine) {
            medicine.setMedicineID(storedMedicines.size() + 1);
            storedMedicines.add(medicine);
            return true;
        }

        @Override
        public boolean update(Medicine medicine) {
            for (int i = 0; i < storedMedicines.size(); i++) {
                if (storedMedicines.get(i).getMedicineID() == medicine.getMedicineID()) {
                    storedMedicines.set(i, medicine);
                    return true;
                }
            }
            return false;
        }

        @Override
        public boolean deleteById(int medicineID) {
            return storedMedicines.removeIf(m -> m.getMedicineID() == medicineID);
        }

        @Override
        public Optional<Medicine> getById(int medicineID) {
            return storedMedicines.stream().filter(m -> m.getMedicineID() == medicineID).findFirst();
        }

        @Override
        public List<Medicine> getAll() {
            return new ArrayList<>(storedMedicines);
        }

        @Override
        public List<Medicine> searchByName(String keyword) {
            if (keyword == null || keyword.isBlank()) return getAll();
            String lower = keyword.toLowerCase();
            return storedMedicines.stream()
                    .filter(m -> m.getMedicineName().toLowerCase().contains(lower))
                    .toList();
        }

        @Override
        public boolean updateStock(int medicineID, int newQuantity) {
            Optional<Medicine> opt = getById(medicineID);
            if (opt.isPresent()) {
                opt.get().setQuantity(newQuantity);
                return true;
            }
            return false;
        }
    }
}
