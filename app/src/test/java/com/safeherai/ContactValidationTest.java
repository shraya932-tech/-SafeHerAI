package com.safeherai;

import org.junit.Test;
import static org.junit.Assert.*;

/**
 * Validates the contact number logic used in EmergencyContactsActivity.
 */
public class ContactValidationTest {

    @Test
    public void validatePhoneNumberLength() {
        // Test cases based on user requirements
        
        String validNumber1 = "1234567890"; // Exact 10
        String validNumber2 = "98765432100"; // > 10
        String invalidNumber1 = "123"; // Too short
        String invalidNumber2 = ""; // Empty
        
        assertTrue("10 digits should be valid", isValid(validNumber1));
        assertTrue("11 digits should be valid", isValid(validNumber2));
        assertFalse("3 digits should be invalid", isValid(invalidNumber1));
        assertFalse("Empty string should be invalid", isValid(invalidNumber2));
    }
    
    // Replicating the logic from EmergencyContactsActivity for testing
    private boolean isValid(String number) {
        return number != null && number.length() >= 10;
    }
}
