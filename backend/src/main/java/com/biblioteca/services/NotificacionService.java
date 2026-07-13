package com.biblioteca.services;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.biblioteca.repositories.UsuarioRepository;

@Service
public class NotificacionService {

    private static final Logger log = LoggerFactory.getLogger(NotificacionService.class);

    private final JdbcTemplate jdbcTemplate;
    private final UsuarioRepository usuarioRepository;
    private final EmailService emailService;

    public NotificacionService(JdbcTemplate jdbcTemplate, UsuarioRepository usuarioRepository, EmailService emailService) {
        this.jdbcTemplate = jdbcTemplate;
        this.usuarioRepository = usuarioRepository;
        this.emailService = emailService;
    }

    @Transactional
    public void registrar(Integer idUsuario, String mensaje, String tipo, String asuntoCorreo) {
        jdbcTemplate.update(
                "INSERT INTO notificacion (id_usuario, mensaje, fecha, tipo, estado) VALUES (?, ?, NOW(), ?, ?)",
                idUsuario,
                mensaje,
                tipo,
                "NO_LEIDA"
        );

        usuarioRepository.findById(idUsuario)
                .filter(usuario -> usuario.getEmail() != null && !usuario.getEmail().isBlank())
                .ifPresent(usuario -> {
                    try {
                        emailService.sendNotificationEmail(
                                usuario.getEmail(),
                                usuario.getFirstname(),
                                asuntoCorreo,
                                mensaje
                        );
                    } catch (Exception ex) {
                        log.warn("Notificacion registrada pero no se pudo enviar el correo al usuario {}: {}",
                                idUsuario, ex.getMessage());
                    }
                });
    }
}
