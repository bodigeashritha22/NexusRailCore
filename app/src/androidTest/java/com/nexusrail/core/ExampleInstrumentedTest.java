package com.nexusrail.core;

import android.content.Context;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import com.nexusrail.core.utils.SessionManager;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;

/**
 * Instrumented test, which will execute on an Android device.
 *
 * @see <a href="http://d.android.com/tools/testing">Testing documentation</a>
 */
@RunWith(AndroidJUnit4.class)
public class ExampleInstrumentedTest {

    @Test
    public void useAppContext() {
        // Context of the app under test.
        Context appContext = InstrumentationRegistry.getInstrumentation().getTargetContext();
        assertEquals("com.nexusrail.core", appContext.getPackageName());
    }

    @Test
    public void testSessionManagerPersistence() {
        Context appContext = InstrumentationRegistry.getInstrumentation().getTargetContext();
        SessionManager sm = SessionManager.getInstance(appContext);

        // Test saving session data (Age and Gender were problematic fields)
        sm.saveSession(
                "test_token",
                "user_123",
                "user",
                "John Doe",
                "john@example.com",
                "9876543210",
                "male",
                28,
                "http://photo.url",
                5,
                4.5f
        );

        // Verify retrieval
        assertEquals("John Doe", sm.getName());
        assertEquals("male", sm.getGender());
        assertEquals(28, sm.getAge());
        assertTrue(sm.isLoggedIn());

        // Test updating specific fields
        sm.updateUser("John Updated", "9999999999", "http://new.url", "other", 30);
        assertEquals("John Updated", sm.getName());
        assertEquals("other", sm.getGender());
        assertEquals(30, sm.getAge());

        // Cleanup
        sm.logout();
        assertFalse(sm.isLoggedIn());
    }
}
