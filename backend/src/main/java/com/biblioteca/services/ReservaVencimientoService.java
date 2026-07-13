package com.biblioteca.services;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReservaVencimientoService {

    private static final Logger log = LoggerFactory.getLogger(ReservaVencimientoService.class);

    private final JdbcTemplate jdbcTemplate;
    private final NotificacionService notificacionService;

    public ReservaVencimientoService(JdbcTemplate jdbcTemplate, NotificacionService notificacionService) {
        this.jdbcTemplate = jdbcTemplate;
        this.notificacionService = notificacionService;
    }

    @Scheduled(fixedDelay = 600000)
    @Transactional
    public void vencerReservasPendientes() {
        List<ReservaVencida> reservas = jdbcTemplate.query("""
            SELECT r.id_reserva, r.id_usuario, r.id_ejemplar, r.tipo_prestamo, l.titulo
            FROM reserva r
            JOIN ejemplar e ON e.id_ejemplar = r.id_ejemplar
            JOIN libro l ON l.id_libro = e.id_libro
            WHERE UPPER(COALESCE(r.estado, 'PENDIENTE')) = 'PENDIENTE'
              AND r.fecha_expiracion IS NOT NULL
              AND r.fecha_expiracion <= NOW()
        """, (rs, rowNum) -> new ReservaVencida(
                rs.getInt("id_reserva"),
                rs.getInt("id_usuario"),
                rs.getInt("id_ejemplar"),
                rs.getString("tipo_prestamo"),
                rs.getString("titulo")
        ));

        for (ReservaVencida reserva : reservas) {
            int updated = jdbcTemplate.update(
                    "UPDATE reserva SET estado = ? WHERE id_reserva = ? AND UPPER(COALESCE(estado, 'PENDIENTE')) = 'PENDIENTE'",
                    "VENCIDA",
                    reserva.idReserva()
            );

            if (updated == 0) {
                continue;
            }

            jdbcTemplate.update(
                    "UPDATE ejemplar SET estado = ? WHERE id_ejemplar = ?",
                    "DISPONIBLE",
                    reserva.idEjemplar()
            );

            String mensaje = "DELIVERY".equalsIgnoreCase(reserva.tipoPrestamo())
                    ? "Tu reserva delivery del libro \"" + reserva.titulo() + "\" fue cancelada automaticamente porque no se pago dentro de 24 horas."
                    : "Tu reserva del libro \"" + reserva.titulo() + "\" fue cancelada automaticamente porque no se confirmo el recojo dentro de 72 horas.";

            try {
                notificacionService.registrar(
                        reserva.idUsuario(),
                        mensaje,
                        "RESERVA",
                        "Reserva cancelada - Biblioteca Nacional del Peru"
                );
            } catch (Exception ex) {
                log.warn("Reserva {} vencida, pero no se pudo notificar al usuario {}: {}",
                        reserva.idReserva(), reserva.idUsuario(), ex.getMessage());
            }
        }
    }

    private record ReservaVencida(Integer idReserva, Integer idUsuario, Integer idEjemplar, String tipoPrestamo, String titulo) {
    }
}
