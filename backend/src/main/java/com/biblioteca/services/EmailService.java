package com.biblioteca.services;
import com.biblioteca.security.*;
import com.biblioteca.repositories.*;
import com.biblioteca.models.*;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailService {
    private final JavaMailSender mailSender;
    private final String from;
    private final String password;

    public EmailService(
            JavaMailSender mailSender,
            @Value("${app.mail.from:}") String from,
            @Value("${spring.mail.password:}") String password
    ) {
        this.mailSender = mailSender;
        this.from = from;
        this.password = password == null ? "" : password.replace(" ", "");
    }

    public void sendTwoFactorCode(String to, String code) {
        validateMailConfiguration();

        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(from);
            message.setTo(to);
            message.setSubject("Codigo de autenticacion BNP");
            message.setText("Tu codigo de autenticacion es: " + code + "\n\nEste codigo vence en 5 minutos.");
            mailSender.send(message);
        } catch (Exception ex) {
            System.out.println("No se pudo enviar el correo 2FA. Codigo para " + to + ": " + code);
            System.out.println("Motivo del fallo SMTP: " + ex.getMessage());
            throw new IllegalStateException("No se pudo enviar el codigo por correo. Revisa las credenciales SMTP de Gmail.");
        }
    }

    public void sendPasswordResetCode(String to, String code) {
        validateMailConfiguration();

        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(from);
            message.setTo(to);
            message.setSubject("Codigo para restablecer tu contrasena BNP");
            message.setText("Tu codigo para restablecer la contrasena es: " + code
                    + "\n\nEste codigo vence en 10 minutos. Si no solicitaste este cambio, ignora este mensaje.");
            mailSender.send(message);
        } catch (Exception ex) {
            System.out.println("No se pudo enviar el correo de recuperacion. Codigo para " + to + ": " + code);
            System.out.println("Motivo del fallo SMTP: " + ex.getMessage());
            throw new IllegalStateException("No se pudo enviar el codigo por correo. Revisa las credenciales SMTP de Gmail.");
        }
    }

    public void sendVerificationEmail(String to, String token, String firstname) {
        validateMailConfiguration();

        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(from);
            message.setTo(to);
            message.setSubject("Confirma tu correo - Biblioteca Nacional del Peru");
            message.setText("Hola " + firstname + ",\n\n"
                    + "Gracias por crear tu cuenta en la Biblioteca Nacional del Peru.\n\n"
                    + "Para confirmar tu correo, haz clic en el siguiente enlace:\n"
                    + "http://localhost:4200/verificar-correo?token=" + token + "\n\n"
                    + "Este enlace vence en 24 horas.\n\n"
                    + "Si no creaste esta cuenta, ignora este mensaje.");
            mailSender.send(message);
        } catch (Exception ex) {
            System.out.println("No se pudo enviar el correo de verificacion. Token para " + to + ": " + token);
            System.out.println("Motivo: " + ex.getMessage());
            throw new IllegalStateException("No se pudo enviar el correo de verificacion.");
        }
    }

    public void sendReturnReminder(String to, String firstname, String titulo, String fechaLimite, int diasRestantes) {
        validateMailConfiguration();

        try {
            String nombre = firstname == null || firstname.isBlank() ? "usuario" : firstname;
            String plazo = buildReturnDeadlineText(diasRestantes);
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(from);
            message.setTo(to);
            message.setSubject("Recordatorio: Devolucion del libro \"" + titulo + "\"");
            message.setText("Hola " + nombre + ",\n\n"
                    + "Te recordamos que debes devolver el libro \"" + titulo + "\" "
                    + "antes del " + fechaLimite + ".\n\n"
                    + plazo + "\n\n"
                    + "Si ya realizaste la devolucion, ignora este mensaje.\n\n"
                    + "Atentamente,\nBiblioteca Nacional del Peru");
            mailSender.send(message);
        } catch (Exception ex) {
            System.out.println("No se pudo enviar el recordatorio a " + to + " para \"" + titulo + "\"");
            System.out.println("Motivo: " + ex.getMessage());
            throw new IllegalStateException("No se pudo enviar el recordatorio.");
        }
    }

    private String buildReturnDeadlineText(int diasRestantes) {
        if (diasRestantes < 0) {
            int diasVencidos = Math.abs(diasRestantes);
            return "El plazo de devolucion vencio hace " + diasVencidos + (diasVencidos == 1 ? " dia." : " dias.");
        }
        if (diasRestantes == 0) {
            return "El libro debe devolverse hoy.";
        }
        if (diasRestantes == 1) {
            return "Te queda 1 dia para realizar la devolucion.";
        }
        return "Te quedan " + diasRestantes + " dias para realizar la devolucion.";
    }

    public void sendNotificationEmail(String to, String firstname, String subject, String notificationMessage) {
        validateMailConfiguration();

        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(from);
            message.setTo(to);
            message.setSubject(subject);
            message.setText("Hola " + (firstname == null || firstname.isBlank() ? "usuario" : firstname) + ",\n\n"
                    + notificationMessage + "\n\n"
                    + "Atentamente,\nBiblioteca Nacional del Peru");
            mailSender.send(message);
        } catch (Exception ex) {
            System.out.println("No se pudo enviar la notificacion por correo a " + to + ".");
            System.out.println("Motivo: " + ex.getMessage());
            throw new IllegalStateException("No se pudo enviar la notificacion por correo.");
        }
    }

    public void sendDeliveryCode(String to, String firstname, String titulo, String codigoEntrega) {
        validateMailConfiguration();

        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(from);
            message.setTo(to);
            message.setSubject("Codigo de entrega de tu delivery - Biblioteca Nacional del Peru");
            message.setText("Hola " + (firstname == null || firstname.isBlank() ? "usuario" : firstname) + ",\n\n"
                    + "Tu pago de delivery fue registrado correctamente.\n\n"
                    + "Libro: " + titulo + "\n"
                    + "Codigo de entrega: " + codigoEntrega + "\n\n"
                    + "Cuando el repartidor llegue, dale este codigo para confirmar la entrega del libro.\n\n"
                    + "Atentamente,\nBiblioteca Nacional del Peru");
            mailSender.send(message);
        } catch (Exception ex) {
            System.out.println("No se pudo enviar el codigo de entrega a " + to + ". Codigo: " + codigoEntrega);
            System.out.println("Motivo: " + ex.getMessage());
            throw new IllegalStateException("No se pudo enviar el codigo de entrega por correo.");
        }
    }

    public void sendDeliveryDeliveredConfirmation(String to, String firstname, String titulo, String fechaEntrega) {
        validateMailConfiguration();

        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(from);
            message.setTo(to);
            message.setSubject("Delivery entregado - Biblioteca Nacional del Peru");
            message.setText("Hola " + (firstname == null || firstname.isBlank() ? "usuario" : firstname) + ",\n\n"
                    + "Confirmamos que tu delivery fue entregado correctamente.\n\n"
                    + "Libro: " + titulo + "\n"
                    + "Fecha de entrega: " + fechaEntrega + "\n\n"
                    + "Recuerda devolver el libro dentro del plazo indicado en tu cuenta.\n\n"
                    + "Atentamente,\nBiblioteca Nacional del Peru");
            mailSender.send(message);
        } catch (Exception ex) {
            System.out.println("No se pudo enviar la confirmacion de entrega a " + to + ".");
            System.out.println("Motivo: " + ex.getMessage());
            throw new IllegalStateException("No se pudo enviar la confirmacion de entrega por correo.");
        }
    }

    public void sendFinePaymentConfirmation(String to, String firstname, String titulo, String monto, String metodoPago) {
        validateMailConfiguration();

        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(from);
            message.setTo(to);
            message.setSubject("Confirmacion de pago de multa - Biblioteca Nacional del Peru");
            message.setText("Hola " + (firstname == null || firstname.isBlank() ? "usuario" : firstname) + ",\n\n"
                    + "Hemos registrado correctamente el pago de tu multa.\n\n"
                    + "Libro: " + titulo + "\n"
                    + "Monto pagado: " + monto + "\n"
                    + "Medio de pago: " + metodoPago + "\n\n"
                    + "Tu multa ya figura como pagada en el sistema.\n\n"
                    + "Atentamente,\nBiblioteca Nacional del Peru");
            mailSender.send(message);
        } catch (Exception ex) {
            System.out.println("No se pudo enviar el correo de confirmacion de pago de multa a " + to + ".");
            System.out.println("Motivo: " + ex.getMessage());
            throw new IllegalStateException("No se pudo enviar la confirmacion de pago por correo.");
        }
    }

    private void validateMailConfiguration() {
        if (from == null || from.isBlank() || password == null || password.isBlank()) {
            throw new IllegalStateException("Correo SMTP no configurado. Define MAIL_USERNAME y MAIL_PASSWORD antes de iniciar Spring Boot.");
        }
    }
}

