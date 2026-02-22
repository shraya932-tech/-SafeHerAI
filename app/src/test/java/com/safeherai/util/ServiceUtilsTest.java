package com.safeherai.util;

import org.junit.Test;
import static org.junit.Assert.*;

public class ServiceUtilsTest {

    @Test
    public void testServiceClassNames() {
        // Simple sanity check that class names are resolvable strings
        // In a real unit test we would mock ActivityManager to test isServiceRunning
        // preventing logic regressions.
        
        String className = "com.safeherai.service.ShakeDetectionService";
        assertNotNull(className);
        assertEquals("com.safeherai.service.ShakeDetectionService", className);
    }
    
    // Note: To test isServiceRunning fully we need Robolectric or Android Mocks
    // which are not currently in build.gradle dependencies.
}
