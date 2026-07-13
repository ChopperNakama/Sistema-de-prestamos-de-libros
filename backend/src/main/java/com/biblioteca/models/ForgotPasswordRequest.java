package com.biblioteca.models;

public class ForgotPasswordRequest {
    private String recoveryType;
    private String identifier;

    public ForgotPasswordRequest() {
    }

    public ForgotPasswordRequest(String recoveryType, String identifier) {
        this.recoveryType = recoveryType;
        this.identifier = identifier;
    }

    public String getRecoveryType() {
        return recoveryType;
    }

    public void setRecoveryType(String recoveryType) {
        this.recoveryType = recoveryType;
    }

    public String getIdentifier() {
        return identifier;
    }

    public void setIdentifier(String identifier) {
        this.identifier = identifier;
    }
}

