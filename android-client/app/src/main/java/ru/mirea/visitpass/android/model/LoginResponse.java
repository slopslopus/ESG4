package ru.mirea.visitpass.android.model;

public class LoginResponse {
    public String accessToken;
    public String refreshToken;
    public UserDto user;
    public boolean mustChangePassword;
}
