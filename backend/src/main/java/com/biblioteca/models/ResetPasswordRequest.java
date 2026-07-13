package com.biblioteca.models;

public class ResetPasswordRequest {
    private String username;
    private String code;
    private String password;

    public ResetPasswordRequest() {
    }

    public ResetPasswordRequest(String username, String code, String password) {
        this.username = username;
        this.code = code;
        this.password = password;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }
}

