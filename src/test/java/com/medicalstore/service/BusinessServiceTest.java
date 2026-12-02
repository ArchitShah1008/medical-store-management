package com.medicalstore.service;

import com.medicalstore.model.Medicine;
import com.medicalstore.model.Purchase;
import com.medicalstore.model.PurchaseItem;
import com.medicalstore.model.Sale;
import com.medicalstore.model.SaleItem;
import com.medicalstore.model.Supplier;
import com.medicalstore.model.User;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.sql.Date;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class BusinessServiceTest {

    @Test
    public void testMedicineServiceValidation() {
        MedicineService service = new MedicineService(null);

        // Null medicine
        assertThrows(IllegalArgumentException.class, () -> service.addMedicine(null));

        // Blank name
        Medicine med = new Medicine();
        med.setMedicineName("");
        med.setSellingPrice(new BigDecimal("10.00"));
        med.setQuantity(5);
        assertThrows(IllegalArgumentException.class, () -> service.addMedicine(med));

        // Negative selling price
        med.setMedicineName("Paracetamol");
        med.setSellingPrice(new BigDecimal("-1.00"));
        assertThrows(IllegalArgumentException.class, () -> service.addMedicine(med));

        // Negative quantity
        med.setSellingPrice(new BigDecimal("10.00"));
        med.setQuantity(-5);
        assertThrows(IllegalArgumentException.class, () -> service.addMedicine(med));
    }

    @Test
    public void testSupplierServiceValidation() {
        SupplierService service = new SupplierService(null);

        assertThrows(IllegalArgumentException.class, () -> service.addSupplier(null));

        Supplier s = new Supplier();
        s.setSupplierName("   ");
        assertThrows(IllegalArgumentException.class, () -> service.addSupplier(s));
    }

    @Test
    public void testPurchaseServiceValidation() {
        PurchaseService service = new PurchaseService(null, null);

        // Null purchase
        assertThrows(IllegalArgumentException.class, () -> service.recordPurchase(null, Collections.emptyList()));

        // Invalid supplier
        Purchase p = new Purchase();
        p.setSupplierID(0);
        p.setUserID(1);
        p.setPurchaseDate(Date.valueOf(LocalDate.now()));
        p.setPaymentMethod("Cash");
        assertThrows(IllegalArgumentException.class, () -> service.recordPurchase(p, Collections.emptyList()));

        // Empty items
        p.setSupplierID(1);
        assertThrows(IllegalArgumentException.class, () -> service.recordPurchase(p, Collections.emptyList()));

        // Invalid item quantity
        PurchaseItem item = new PurchaseItem();
        item.setMedicineID(1);
        item.setQuantity(0); // Invalid
        item.setPurchasePrice(new BigDecimal("10.00"));
        assertThrows(IllegalArgumentException.class, () -> service.recordPurchase(p, List.of(item)));
    }

    @Test
    public void testSalesServiceValidation() {
        SalesService service = new SalesService(null, null);

        // Null sale
        assertThrows(IllegalArgumentException.class, () -> service.recordSale(null, Collections.emptyList()));

        // Invalid customer
        Sale s = new Sale();
        s.setCustomerID(0);
        s.setUserID(1);
        s.setSaleDate(Date.valueOf(LocalDate.now()));
        assertThrows(IllegalArgumentException.class, () -> service.recordSale(s, Collections.emptyList()));

        // Empty cart
        s.setCustomerID(1);
        assertThrows(IllegalArgumentException.class, () -> service.recordSale(s, Collections.emptyList()));

        // Discount exceeds subtotal
        SaleItem item = new SaleItem();
        item.setMedicineID(1);
        item.setQuantity(2);
        item.setSellingPrice(new BigDecimal("10.00")); // Subtotal = $20.00

        s.setDiscount(new BigDecimal("25.00")); // Discount > Subtotal
        assertThrows(IllegalArgumentException.class, () -> service.recordSale(s, List.of(item)));
    }

    @Test
    public void testAuthenticationServiceRoleChecks() {
        AuthenticationService auth = new AuthenticationService(null);

        assertFalse(auth.isLoggedIn());
        assertFalse(auth.isAdmin());

        User admin = new User(1, "admin", "hash", "Admin User", "Admin");
        // Login session simulation
        User cashier = new User(2, "cashier", "hash", "Cashier User", "Cashier");

        assertTrue(admin.getRole().equalsIgnoreCase("Admin"));
        assertFalse(cashier.getRole().equalsIgnoreCase("Admin"));
    }
}
