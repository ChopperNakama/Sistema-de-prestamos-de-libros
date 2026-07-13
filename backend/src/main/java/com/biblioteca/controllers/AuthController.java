package com.biblioteca.controllers;
import com.biblioteca.services.*;
import com.biblioteca.models.*;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auth")
public class AuthController {
    
    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }
    
    @PostMapping(value = "login")
    public ResponseEntity<AuthResponse> login(@RequestBody LoginRequest request)
    {
        return ResponseEntity.ok(authService.login(request));
    }

    @PostMapping(value = "register")
    public ResponseEntity<AuthResponse> register(@RequestBody RegisterRequest request)
    {
        return ResponseEntity.ok(authService.register(request));
    }

    @PostMapping(value = "verify-code")
    public ResponseEntity<AuthResponse> verifyCode(@RequestBody VerifyCodeRequest request)
    {
        return ResponseEntity.ok(authService.verifyCode(request));
    }

    @PostMapping(value = "forgot-password")
    public ResponseEntity<AuthResponse> forgotPassword(@RequestBody ForgotPasswordRequest request)
    {
        return ResponseEntity.ok(authService.forgotPassword(request));
    }

    @PostMapping(value = "reset-password")
    public ResponseEntity<AuthResponse> resetPassword(@RequestBody ResetPasswordRequest request)
    {
        return ResponseEntity.ok(authService.resetPassword(request));
    }

    @GetMapping(value = "verify-email")
    public ResponseEntity<AuthResponse> verifyEmail(@RequestParam String token)
    {
        return ResponseEntity.ok(authService.verifyEmail(token));
    }
}

