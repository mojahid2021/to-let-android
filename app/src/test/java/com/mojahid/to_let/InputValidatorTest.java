package com.mojahid.to_let;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import com.mojahid.to_let.util.InputValidator;

import org.junit.Test;

public class InputValidatorTest {

    @Test
    public void validateName_checksRequiredAndMax50() {
        assertNotNull(InputValidator.validateName("", "First name"));
        assertNotNull(InputValidator.validateName("   ", "First name"));
        assertNull(InputValidator.validateName("Sarah", "First name"));

        String tooLong = "A".repeat(51);
        assertNotNull(InputValidator.validateName(tooLong, "First name"));
        assertNull(InputValidator.validateName("A".repeat(50), "First name"));
    }

    @Test
    public void validateEmail_checksFormat() {
        assertNotNull(InputValidator.validateEmail(""));
        assertNotNull(InputValidator.validateEmail("invalid-email"));
        assertNotNull(InputValidator.validateEmail("user@domain"));
        assertNull(InputValidator.validateEmail("farhana.akter@example.com"));
    }

    @Test
    public void validatePhone_requiresCountryCodeE164AndNormalizesSpaces() {
        assertNotNull(InputValidator.validatePhone(""));
        assertNotNull(InputValidator.validatePhone("5551234567"));
        assertNotNull(InputValidator.validatePhone("+0123456789"));
        assertNull(InputValidator.validatePhone("+15551234567"));
        assertNull(InputValidator.validatePhone("+880 1712 345678"));
        assertEquals("+8801712345678", InputValidator.normalizePhone(" +880 1712-345678 "));
        assertEquals("+8801 XXX XXX678", InputValidator.maskPhone("+8801712345678"));
    }

    @Test
    public void validatePassword_checksMin6AndMax100() {
        assertNotNull(InputValidator.validatePassword("", 100));
        assertNotNull(InputValidator.validatePassword("12345", 100));
        assertNull(InputValidator.validatePassword("123456", 100));
        assertNotNull(InputValidator.validatePassword("a".repeat(101), 100));
    }

    @Test
    public void validateConfirmPassword_matches() {
        assertNotNull(InputValidator.validateConfirmPassword("Secret123", ""));
        assertNotNull(InputValidator.validateConfirmPassword("Secret123", "Secret124"));
        assertNull(InputValidator.validateConfirmPassword("Secret123", "Secret123"));
    }

    @Test
    public void validateOtp_requiresExactly6Digits() {
        assertNotNull(InputValidator.validateOtp(""));
        assertNotNull(InputValidator.validateOtp("12345"));
        assertNotNull(InputValidator.validateOtp("12345a"));
        assertNull(InputValidator.validateOtp("384912"));
    }
}
