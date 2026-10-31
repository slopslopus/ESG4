package ru.mirea.visitpass.android.security;

import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.List;

public class PasswordPolicyTest {

    @Test
    public void sevenCharsFails() {
        List<String> errors = PasswordPolicy.validate("a1bcdef");
        assertTrue(errors.size() > 0);
    }

    @Test
    public void eightCharsWithoutDigitFails() {
        List<String> errors = PasswordPolicy.validate("abcdefgh");
        assertTrue(errors.size() > 0);
    }

    @Test
    public void eightCharsWithoutLetterFails() {
        List<String> errors = PasswordPolicy.validate("12345678");
        assertTrue(errors.size() > 0);
    }

    @Test
    public void validPasswordPasses() {
        List<String> errors = PasswordPolicy.validate("a1bcdefg");
        assertTrue(errors.isEmpty());
    }

    @Test
    public void emptyFails() {
        assertTrue(PasswordPolicy.validate("").size() > 0);
    }

    @Test
    public void nullFails() {
        assertTrue(PasswordPolicy.validate(null).size() > 0);
    }
}
