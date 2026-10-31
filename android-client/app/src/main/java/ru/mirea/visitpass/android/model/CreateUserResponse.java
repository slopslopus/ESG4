package ru.mirea.visitpass.android.model;

import java.util.Set;

public class CreateUserResponse {
    public String id;
    public String email;
    public String name;
    public Set<String> roles;
    public boolean active;
    public boolean mustChangePassword;
    public String temporaryPassword;
}
