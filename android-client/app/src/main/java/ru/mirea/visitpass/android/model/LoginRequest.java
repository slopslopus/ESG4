package ru.mirea.visitpass.android.model;

public class LoginRequest {
    public String email;
    public String password;
    public String clientType;

    public LoginRequest(String email, String password) {
        this.email = email;
        this.password = password;
        this.clientType = "NATIVE";
    }
}
