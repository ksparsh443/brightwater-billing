package example.brightwater.services;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;

import org.junit.Test;

public class PasswordHasherTest {

    @Test
    public void givesTheSameHashForTheSamePassword() throws Exception {
        assertEquals(PasswordHasher.hash("sample"), PasswordHasher.hash("sample"));
    }

    @Test
    public void givesDifferentHashesForDifferentPasswords() throws Exception {
        assertNotEquals(PasswordHasher.hash("sample"), PasswordHasher.hash("Sample"));
    }
}
