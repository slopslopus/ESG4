package ru.mirea.visitpass.android.model;

import java.util.List;

public class UserDto {
    public String id;
    public String email;
    public String name;
    public List<String> roles;
    public boolean active;
    public boolean mustChangePassword;
}
