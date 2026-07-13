package com.biblioteca.models;

public class AuthResponse {
    String token; 
    boolean requiresTwoFactor;
    String message;

    public AuthResponse(String token) {
        this.token = token;
    }

    public AuthResponse(String token, boolean requiresTwoFactor, String message) {
        this.token = token;
        this.requiresTwoFactor = requiresTwoFactor;
        this.message = message;
    }

    public String getToken() {
        return token;
    }

    public boolean isRequiresTwoFactor() {
        return requiresTwoFactor;
    }

    public String getMessage() {
        return message;
    }
}

