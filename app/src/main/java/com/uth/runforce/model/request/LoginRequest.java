package com.uth.runforce.model.request;

public class LoginRequest {
    private final String correo;
    private final String password;

    public LoginRequest(String correo, String password) {
        this.correo = correo;
        this.password = password;
    }
}
