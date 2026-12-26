package me.rainma22.raymond.llm.tools;

import org.junit.jupiter.api.Test;

import me.rainma22.raymond.llm.tools.UserIdValidator;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UserIdValidatorTest {

    @Test
    void acceptsValidSnowflakeAndMentions() {
        assertEquals(Optional.of("123456789012345678"), UserIdValidator.normalize("123456789012345678"));
        assertEquals(Optional.of("123456789012345678"), UserIdValidator.normalize("  123456789012345678  "));
        assertEquals(Optional.of("123456789012345678"), UserIdValidator.normalize("<@123456789012345678>"));
        assertEquals(Optional.of("123456789012345678"), UserIdValidator.normalize("<@!123456789012345678>"));
        assertTrue(UserIdValidator.isValid("1234567890123456789"));
        assertEquals("123456789012345678", UserIdValidator.requireValid("<@123456789012345678>"));
    }

    @Test
    void rejectsInvalidIds() {
        assertFalse(UserIdValidator.isValid(null));
        assertFalse(UserIdValidator.isValid(""));
        assertFalse(UserIdValidator.isValid("   "));
        assertFalse(UserIdValidator.isValid("alice"));
        assertFalse(UserIdValidator.isValid("@alice"));
        assertFalse(UserIdValidator.isValid("12345"));
        assertFalse(UserIdValidator.isValid("<@abc>"));
        assertFalse(UserIdValidator.isValid("<@>"));
        assertFalse(UserIdValidator.isValid("<@!>"));
        assertFalse(UserIdValidator.isValid("99999999999999999999")); // exceeds unsigned 64-bit max
        assertThrows(IllegalArgumentException.class, () -> UserIdValidator.requireValid("not-an-id"));
    }
}
