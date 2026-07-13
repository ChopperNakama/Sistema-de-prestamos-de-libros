package com.biblioteca.models;

import java.time.LocalDateTime;

public class TwoFactorCode {
    private final String code;
    private final LocalDateTime expiresAt;

    public TwoFactorCode(String code, LocalDateTime expiresAt) {
        this.code = code;
        this.expiresAt = expiresAt;
    }

    public boolean isValid(String code) {
        return this.code.equals(code) && LocalDateTime.now().isBefore(expiresAt);
    }
}

