package com.medicalstore.util;

import com.medicalstore.dao.impl.UserDAOImpl;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.*;

public class PasswordSecurityTest {

    @Test
    public void testPasswordHashingAndVerification() throws Exception {
        UserDAOImpl userDAO = new UserDAOImpl();

        Method hashMethod = UserDAOImpl.class.getDeclaredMethod("hashPassword", String.class);
        hashMethod.setAccessible(true);

        Method verifyMethod = UserDAOImpl.class.getDeclaredMethod("verifyPassword", String.class, String.class);
        verifyMethod.setAccessible(true);

        String rawPassword = "SecurePassword@123";
        String hash = (String) hashMethod.invoke(userDAO, rawPassword);

        assertNotNull(hash);
        assertTrue(hash.startsWith("pbkdf2_sha256$210000$"));

        // Verification with correct password
        boolean matches = (boolean) verifyMethod.invoke(userDAO, rawPassword, hash);
        assertTrue(matches);

        // Verification with wrong password
        boolean wrongMatches = (boolean) verifyMethod.invoke(userDAO, "WrongPassword!", hash);
        assertFalse(wrongMatches);

        // Verification with tampered hash
        boolean tamperedMatches = (boolean) verifyMethod.invoke(userDAO, rawPassword, "invalid$hash$data$here");
        assertFalse(tamperedMatches);
    }
}
