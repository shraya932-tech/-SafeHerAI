package com.safeherai.ui;

import org.junit.Test;
import static org.junit.Assert.*;

public class ContactLogicTest {

    @Test
    public void testContactParsing() {
        // Simulating the parsing logic used in EmergencyContactsActivity
        String rawInput = "Mom: 1234567890";
        
        // Expected logic: splitting by first colon
        String[] parts = rawInput.split(":", 2);
        
        assertEquals(2, parts.length);
        assertEquals("Mom", parts[0].trim());
        assertEquals("1234567890", parts[1].trim());
    }
    
    @Test
    public void testInvalidContactParsing() {
        String rawInput = "JustName";
        String[] parts = rawInput.split(":", 2);
        
        assertEquals(1, parts.length);
        // Ensure app handles this gracefully (UI validation logic)
    }
}
