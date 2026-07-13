package com.biblioteca.services;
import com.biblioteca.security.*;
import com.biblioteca.repositories.*;
import com.biblioteca.models.*;

import java.time.LocalDateTime;
import java.security.SecureRandom;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.biblioteca.security.JwtService;
import com.biblioteca.models.Role;
import com.biblioteca.models.Usuario;
import com.biblioteca.repositories.UsuarioRepository;
import static com.biblioteca.services.StringUtils.isBlank;
import static com.biblioteca.services.StringUtils.maskEmail;

@Service
public class AuthService {

    private final UsuarioRepository userRepository;
    private final JwtService jwtService;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final EmailService emailService;
    private final SecureRandom secureRandom = new SecureRandom();
    private final Map<String, TwoFactorCode> twoFactorCodes = new ConcurrentHashMap<>();
    private final Map<String, TwoFactorCode> passwordResetCodes = new ConcurrentHashMap<>();
    private final Map<String, String> verificationTokens = new ConcurrentHashMap<>();

    public AuthService(
            UsuarioRepository userRepository,
            JwtService jwtService,
            PasswordEncoder passwordEncoder,
            AuthenticationManager authenticationManager,
            EmailService emailService
    ) {
        this.userRepository = userRepository;
        this.jwtService = jwtService;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.emailService = emailService;
    }

    public AuthResponse login(LoginRequest request) {
        String identifier = request.getUsername() == null ? "" : request.getUsername().trim();
        validateDocumentOrEmailIdentifier(identifier);
        authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(identifier, request.getPassword()));
        Usuario user = findUserByDocumentOrEmail(identifier);

        if (!user.isEmailVerified()) {
            String newToken = UUID.randomUUID().toString();
            verificationTokens.put(newToken, user.getUsername());
            String message = sendVerificationEmail(user.getEmail(), newToken, user.getFirstname());
            throw new IllegalArgumentException("Debes verificar tu correo antes de iniciar sesion. Se envio un nuevo enlace de verificacion a " + maskEmail(user.getEmail()) + ".");
        }

        if (isBlank(user.getEmail())) {
            throw new IllegalArgumentException("Tu cuenta no tiene un correo vinculado para enviar el codigo de autenticacion.");
        }

        String code = generateCode();
        twoFactorCodes.put(user.getUsername(), new TwoFactorCode(code, LocalDateTime.now().plusMinutes(5)));
        String message = sendTwoFactorCode(user.getEmail(), code);

        return new AuthResponse(null, true, message);

    }

    public AuthResponse verifyCode(VerifyCodeRequest request) {
        if (isBlank(request.getUsername()) || isBlank(request.getCode())) {
            throw new IllegalArgumentException("Ingresa el codigo de autenticacion.");
        }

        Usuario user = findUserByDocumentOrEmail(request.getUsername());
        TwoFactorCode storedCode = twoFactorCodes.get(user.getUsername());
        if (storedCode == null || !storedCode.isValid(request.getCode())) {
            throw new IllegalArgumentException("Codigo invalido o vencido. Vuelve a iniciar sesion.");
        }

        twoFactorCodes.remove(user.getUsername());

        return new AuthResponse(jwtService.getToken(user), false, "Autenticacion completada.");
    }

    public AuthResponse forgotPassword(ForgotPasswordRequest request) {
        if (request == null || isBlank(request.getRecoveryType()) || isBlank(request.getIdentifier())) {
            throw new IllegalArgumentException("Ingresa tu DNI o correo para recuperar la contrasena.");
        }

        Usuario user = findUserForPasswordRecovery(request);
        if (isBlank(user.getEmail())) {
            throw new IllegalArgumentException("Tu cuenta no tiene un correo vinculado para recuperar la contrasena.");
        }

        String code = generateCode();
        passwordResetCodes.put(user.getUsername(), new TwoFactorCode(code, LocalDateTime.now().plusMinutes(10)));
        String message = sendPasswordResetCode(user.getEmail(), code);

        return new AuthResponse(null, true, message);
    }

    public AuthResponse resetPassword(ResetPasswordRequest request) {
        if (request == null || isBlank(request.getUsername()) || isBlank(request.getCode()) || isBlank(request.getPassword())) {
            throw new IllegalArgumentException("Ingresa el codigo y la nueva contrasena.");
        }

        if (request.getPassword().length() < 8) {
            throw new IllegalArgumentException("La contrasena debe tener al menos 8 caracteres.");
        }

        Usuario user = findUserByDocumentOrEmail(request.getUsername());
        TwoFactorCode storedCode = passwordResetCodes.get(user.getUsername());
        if (storedCode == null || !storedCode.isValid(request.getCode())) {
            throw new IllegalArgumentException("Codigo invalido o vencido. Solicita uno nuevo.");
        }

        user.setPassword(passwordEncoder.encode(request.getPassword()));
        userRepository.save(user);
        passwordResetCodes.remove(user.getUsername());
        twoFactorCodes.remove(user.getUsername());

        return new AuthResponse(null, false, "Contrasena actualizada correctamente. Ya puedes iniciar sesion.");
    }

    public AuthResponse register(RegisterRequest request) {
        validateRegisterRequest(request);

        if (userRepository.findByNumeroDocumento(request.getUsername()).isPresent()) {
            throw new IllegalArgumentException("Ya existe una cuenta registrada con ese documento.");
        }

        if (request.getEmail() != null && userRepository.findByEmail(request.getEmail()).isPresent()) {
            throw new IllegalArgumentException("Ya existe una cuenta registrada con ese correo.");
        }

        Usuario user = new Usuario();
        user.setNumeroDocumento(request.getUsername());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setFirstname(request.getFirstname());
        user.setLastname(request.getLastname());
        user.setDocumentType(request.getDocumentType());
        user.setEmail(request.getEmail());
        user.setPhone(request.getPhone());
        user.setFechaRegistro(LocalDateTime.now());
        user.setRole(Role.USER);

        userRepository.save(user);

        String verificationToken = UUID.randomUUID().toString();
        verificationTokens.put(verificationToken, user.getUsername());
        String message = sendVerificationEmail(user.getEmail(), verificationToken, user.getFirstname());

        return new AuthResponse(null, false, message);
        
    }

    public AuthResponse verifyEmail(String token) {
        if (isBlank(token)) {
            throw new IllegalArgumentException("Token de verificacion invalido.");
        }

        String username = verificationTokens.get(token);
        if (username == null) {
            throw new IllegalArgumentException("Token de verificacion invalido o vencido.");
        }

        Usuario user = userRepository.findByNumeroDocumento(username)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado."));

        user.setEmailVerified(true);
        userRepository.save(user);
        verificationTokens.remove(token);

        return new AuthResponse(null, false, "Correo verificado correctamente. Ya puedes iniciar sesion.");
    }

    private void validateRegisterRequest(RegisterRequest request) {
        if (isBlank(request.getUsername()) || isBlank(request.getPassword()) || isBlank(request.getFirstname())
                || isBlank(request.getLastname()) || isBlank(request.getEmail())) {
            throw new IllegalArgumentException("Completa todos los campos obligatorios para crear tu cuenta.");
        }

        request.setDocumentType("dni");
        if (!request.getUsername().matches("^[0-9]{8}$")) {
            throw new IllegalArgumentException("El DNI debe tener exactamente 8 digitos.");
        }

        if (request.getPassword().length() < 8) {
            throw new IllegalArgumentException("La contrasena debe tener al menos 8 caracteres.");
        }
    }

    private Usuario findUserForPasswordRecovery(ForgotPasswordRequest request) {
        String recoveryType = request.getRecoveryType().trim().toLowerCase();
        String identifier = request.getIdentifier().trim();

        if ("dni".equals(recoveryType)) {
            if (!identifier.matches("^[0-9]{8}$")) {
                throw new IllegalArgumentException("El DNI debe tener exactamente 8 digitos.");
            }

            return userRepository.findByNumeroDocumento(identifier)
                    .orElseThrow(() -> new IllegalArgumentException("No existe una cuenta registrada con ese DNI."));
        }

        if ("email".equals(recoveryType)) {
            return userRepository.findByEmail(identifier)
                    .orElseThrow(() -> new IllegalArgumentException("No existe una cuenta registrada con ese correo."));
        }

        throw new IllegalArgumentException("Selecciona DNI o correo electronico.");
    }

    private Usuario findUserByDocumentOrEmail(String identifier) {
        String value = identifier.trim();
        if (value.contains("@")) {
            return userRepository.findByEmail(value)
                    .orElseThrow(() -> new IllegalArgumentException("No existe una cuenta registrada con ese correo."));
        }

        validateDocumentOrEmailIdentifier(value);

        return userRepository.findByNumeroDocumento(value)
                .orElseThrow(() -> new IllegalArgumentException("No existe una cuenta registrada con ese DNI."));
    }

    private void validateDocumentOrEmailIdentifier(String identifier) {
        if (isBlank(identifier) || identifier.contains("@")) {
            return;
        }

        if (identifier.matches("^[0-9]+$") && !identifier.matches("^[0-9]{8}$")) {
            throw new IllegalArgumentException("El DNI debe tener exactamente 8 digitos.");
        }
    }

    private String generateCode() {
        return String.format("%06d", secureRandom.nextInt(1_000_000));
    }

    private String sendVerificationEmail(String email, String token, String firstname) {
        try {
            emailService.sendVerificationEmail(email, token, firstname);
            return "Te enviamos un enlace de verificacion a " + maskEmail(email) + ".";
        } catch (IllegalStateException ex) {
            throw ex;
        }
    }

    private String sendTwoFactorCode(String email, String code) {
        try {
            emailService.sendTwoFactorCode(email, code);
            return "Te enviamos un codigo de autenticacion a " + maskEmail(email) + ".";
        } catch (IllegalStateException ex) {
            throw ex;
        }
    }

    private String sendPasswordResetCode(String email, String code) {
        try {
            emailService.sendPasswordResetCode(email, code);
            return "Te enviamos un codigo de recuperacion a " + maskEmail(email) + ".";
        } catch (IllegalStateException ex) {
            throw ex;
        }
    }

}

