package ru.mirea.visitpass.android.security;

import java.util.ArrayList;
import java.util.List;

public final class PasswordPolicy {

    private PasswordPolicy() {
    }

    public static List<String> validate(String password) {
        List<String> errors = new ArrayList<>();
        if (password == null || password.isEmpty()) {
            errors.add("Password must not be empty");
            return errors;
        }
        if (password.length() < 8) {
            errors.add("Password must be at least 8 characters");
        }
        boolean hasLetter = false;
        boolean hasDigit = false;
        for (char c : password.toCharArray()) {
            hasLetter |= Character.isLetter(c);
            hasDigit |= Character.isDigit(c);
            if (hasLetter && hasDigit) {
                break;
            }
        }
        if (!hasLetter) {
            errors.add("Password must contain at least one letter");
        }
        if (!hasDigit) {
            errors.add("Password must contain at least one digit");
        }
        return errors;
    }
}
