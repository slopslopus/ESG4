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
        for (int i = 0; i < password.length(); i++) {
            char c = password.charAt(i);
            if (Character.isLetter(c)) {
                hasLetter = true;
            }
            if (Character.isDigit(c)) {
                hasDigit = true;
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
