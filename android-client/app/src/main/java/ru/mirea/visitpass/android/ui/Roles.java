package ru.mirea.visitpass.android.ui;

import java.util.List;

import ru.mirea.visitpass.android.model.UserDto;

/** Role checks shared by list, card and form screens. */
public final class Roles {

    private Roles() {
    }

    public static boolean hasRole(UserDto user, String role) {
        if (user == null || user.roles == null) {
            return false;
        }
        for (String r : user.roles) {
            if (role.equalsIgnoreCase(r)) {
                return true;
            }
        }
        return false;
    }

    public static boolean isAdmin(UserDto user) {
        return hasRole(user, "ADMIN");
    }

    public static boolean canWrite(UserDto user) {
        return hasRole(user, "OPERATOR") || hasRole(user, "ADMIN");
    }

    public static boolean isAdmin(List<String> roles) {
        if (roles == null) {
            return false;
        }
        for (String role : roles) {
            if ("ADMIN".equalsIgnoreCase(role)) {
                return true;
            }
        }
        return false;
    }
}
