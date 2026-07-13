package com.biblioteca.services;

import com.biblioteca.models.RepartidorDeliveryDTO;
import com.biblioteca.models.RepartidorEstadoDTO;
import com.biblioteca.models.Role;
import com.biblioteca.models.Usuario;
import com.biblioteca.repositories.UsuarioRepository;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class RepartidorService {

    private final JdbcTemplate jdbcTemplate;
    private final UsuarioRepository usuarioRepository;
    private final EmailService emailService;

    public RepartidorService(JdbcTemplate jdbcTemplate, UsuarioRepository usuarioRepository, EmailService emailService) {
        this.jdbcTemplate = jdbcTemplate;
        this.usuarioRepository = usuarioRepository;
        this.emailService = emailService;
    }

    public List<RepartidorDeliveryDTO> listarDeliveriesAprobados(String numeroDocumento) {
        Usuario usuario = usuarioRepository.findByNumeroDocumento(numeroDocumento)
                .orElseThrow(() -> new IllegalArgumentException("No existe el usuario autenticado."));

        if (usuario.getRole() == Role.REPARTIDOR) {
            return listarDeliveriesAsignados(usuario.getIdUsuario());
        }

        return listarDeliveriesAprobados();
    }

    public List<RepartidorDeliveryDTO> listarDeliveriesAprobados() {
        String sql = """
            SELECT d.id_delivery, p.id_prestamo,
                   CONCAT(COALESCE(u.nombre, ''), ' ', COALESCE(u.apellido, '')) AS usuario,
                   u.telefono,
                   e.id_ejemplar,
                   l.titulo,
                   e.codigo_barras,
                   dir.direccion,
                   dir.referencia,
                   dir.distrito,
                   dir.ciudad,
                   d.fecha_entrega,
                   d.estado,
                   COALESCE(NULLIF(r.nombre, ''), TRIM(CONCAT(COALESCE(ru.nombre, ''), ' ', COALESCE(ru.apellido, ''))), 'Sin asignar') AS repartidor
            FROM delivery d
            LEFT JOIN repartidor r ON r.id_repartidor = d.id_repartidor
            LEFT JOIN usuario ru ON ru.id_usuario = r.id_usuario
            JOIN prestamo p ON p.id_prestamo = d.id_prestamo
            JOIN usuario u ON u.id_usuario = p.id_usuario
            JOIN direccion dir ON dir.id_direccion = d.id_direccion
            JOIN detalle_prestamo dp ON dp.id_prestamo = p.id_prestamo
            JOIN ejemplar e ON e.id_ejemplar = dp.id_ejemplar
            JOIN libro l ON l.id_libro = e.id_libro
            WHERE UPPER(COALESCE(d.estado, '')) IN ('PAGADO', 'PENDIENTE_ENTREGA', 'EN_PROCESO_ENVIO')
              AND UPPER(COALESCE(p.estado, '')) <> 'DEVUELTO'
              AND UPPER(COALESCE(dp.estado_entrega, 'PENDIENTE_ENTREGA')) <> 'ENTREGADO'
            ORDER BY d.fecha_entrega IS NULL, d.fecha_entrega ASC, d.id_delivery DESC
        """;

        return jdbcTemplate.query(sql, (rs, rowNum) -> new RepartidorDeliveryDTO(
                rs.getInt("id_delivery"),
                rs.getInt("id_prestamo"),
                rs.getInt("id_ejemplar"),
                rs.getString("usuario") == null ? "" : rs.getString("usuario").trim(),
                rs.getString("telefono"),
                rs.getString("titulo"),
                rs.getString("codigo_barras"),
                rs.getString("direccion"),
                rs.getString("referencia"),
                rs.getString("distrito"),
                rs.getString("ciudad"),
                rs.getTimestamp("fecha_entrega") == null ? null : rs.getTimestamp("fecha_entrega").toLocalDateTime(),
                rs.getString("estado"),
                normalizeRepartidor(rs.getString("repartidor"))
        ));
    }

    private List<RepartidorDeliveryDTO> listarDeliveriesAsignados(Integer idUsuario) {
        String sql = """
            SELECT d.id_delivery, p.id_prestamo,
                   CONCAT(COALESCE(u.nombre, ''), ' ', COALESCE(u.apellido, '')) AS usuario,
                   u.telefono,
                   e.id_ejemplar,
                   l.titulo,
                   e.codigo_barras,
                   dir.direccion,
                   dir.referencia,
                   dir.distrito,
                   dir.ciudad,
                   d.fecha_entrega,
                   d.estado,
                   COALESCE(NULLIF(r.nombre, ''), TRIM(CONCAT(COALESCE(ru.nombre, ''), ' ', COALESCE(ru.apellido, ''))), 'Sin asignar') AS repartidor
            FROM delivery d
            JOIN repartidor r ON r.id_repartidor = d.id_repartidor
            LEFT JOIN usuario ru ON ru.id_usuario = r.id_usuario
            JOIN prestamo p ON p.id_prestamo = d.id_prestamo
            JOIN usuario u ON u.id_usuario = p.id_usuario
            JOIN direccion dir ON dir.id_direccion = d.id_direccion
            JOIN detalle_prestamo dp ON dp.id_prestamo = p.id_prestamo
            JOIN ejemplar e ON e.id_ejemplar = dp.id_ejemplar
            JOIN libro l ON l.id_libro = e.id_libro
            WHERE r.id_usuario = ?
              AND UPPER(COALESCE(d.estado, '')) IN ('PENDIENTE_ENTREGA', 'EN_PROCESO_ENVIO')
              AND UPPER(COALESCE(p.estado, '')) <> 'DEVUELTO'
              AND UPPER(COALESCE(dp.estado_entrega, 'PENDIENTE_ENTREGA')) <> 'ENTREGADO'
            ORDER BY d.fecha_entrega IS NULL, d.fecha_entrega ASC, d.id_delivery DESC
        """;

        return jdbcTemplate.query(sql, (rs, rowNum) -> new RepartidorDeliveryDTO(
                rs.getInt("id_delivery"),
                rs.getInt("id_prestamo"),
                rs.getInt("id_ejemplar"),
                rs.getString("usuario") == null ? "" : rs.getString("usuario").trim(),
                rs.getString("telefono"),
                rs.getString("titulo"),
                rs.getString("codigo_barras"),
                rs.getString("direccion"),
                rs.getString("referencia"),
                rs.getString("distrito"),
                rs.getString("ciudad"),
                rs.getTimestamp("fecha_entrega") == null ? null : rs.getTimestamp("fecha_entrega").toLocalDateTime(),
                rs.getString("estado"),
                normalizeRepartidor(rs.getString("repartidor"))
        ), idUsuario);
    }

    public List<RepartidorDeliveryDTO> listarHistorialDeliveries(String numeroDocumento) {
        Usuario usuario = usuarioRepository.findByNumeroDocumento(numeroDocumento)
                .orElseThrow(() -> new IllegalArgumentException("No existe el usuario autenticado."));

        if (usuario.getRole() == Role.REPARTIDOR) {
            return listarHistorialAsignado(usuario.getIdUsuario());
        }

        return listarHistorialAsignado(null);
    }

    private List<RepartidorDeliveryDTO> listarHistorialAsignado(Integer idUsuario) {
        String assignedFilter = idUsuario == null ? "" : "AND r.id_usuario = ? ";
        String sql = """
            SELECT d.id_delivery, p.id_prestamo,
                   CONCAT(COALESCE(u.nombre, ''), ' ', COALESCE(u.apellido, '')) AS usuario,
                   u.telefono,
                   e.id_ejemplar,
                   l.titulo,
                   e.codigo_barras,
                   dir.direccion,
                   dir.referencia,
                   dir.distrito,
                   dir.ciudad,
                   COALESCE(dp.fecha_entrega, d.fecha_entrega) AS fecha_entrega,
                   CASE
                       WHEN UPPER(COALESCE(dp.estado_entrega, '')) = 'ENTREGADO' THEN 'ENTREGADO'
                       WHEN UPPER(COALESCE(p.estado, '')) = 'DEVUELTO' THEN 'DEVUELTO'
                       ELSE d.estado
                   END AS estado,
                   COALESCE(NULLIF(r.nombre, ''), TRIM(CONCAT(COALESCE(ru.nombre, ''), ' ', COALESCE(ru.apellido, ''))), 'Sin asignar') AS repartidor
            FROM delivery d
            JOIN repartidor r ON r.id_repartidor = d.id_repartidor
            LEFT JOIN usuario ru ON ru.id_usuario = r.id_usuario
            JOIN prestamo p ON p.id_prestamo = d.id_prestamo
            JOIN usuario u ON u.id_usuario = p.id_usuario
            JOIN direccion dir ON dir.id_direccion = d.id_direccion
            JOIN detalle_prestamo dp ON dp.id_prestamo = p.id_prestamo
            JOIN ejemplar e ON e.id_ejemplar = dp.id_ejemplar
            JOIN libro l ON l.id_libro = e.id_libro
            WHERE ((UPPER(COALESCE(dp.estado_entrega, '')) = 'ENTREGADO')
                   OR UPPER(COALESCE(d.estado, '')) IN ('ENTREGADO', 'DEVUELTO', 'CANCELADO')
                   OR UPPER(COALESCE(p.estado, '')) = 'DEVUELTO')
        """ + assignedFilter + """
            ORDER BY d.fecha_entrega IS NULL, d.fecha_entrega DESC, d.id_delivery DESC
        """;

        Object[] params = idUsuario == null ? new Object[]{} : new Object[]{idUsuario};
        return jdbcTemplate.query(sql, (rs, rowNum) -> new RepartidorDeliveryDTO(
                rs.getInt("id_delivery"),
                rs.getInt("id_prestamo"),
                rs.getInt("id_ejemplar"),
                rs.getString("usuario") == null ? "" : rs.getString("usuario").trim(),
                rs.getString("telefono"),
                rs.getString("titulo"),
                rs.getString("codigo_barras"),
                rs.getString("direccion"),
                rs.getString("referencia"),
                rs.getString("distrito"),
                rs.getString("ciudad"),
                rs.getTimestamp("fecha_entrega") == null ? null : rs.getTimestamp("fecha_entrega").toLocalDateTime(),
                rs.getString("estado"),
                normalizeRepartidor(rs.getString("repartidor"))
        ), params);
    }

    private String normalizeRepartidor(String value) {
        return value == null || value.isBlank() ? "Sin asignar" : value.trim();
    }

    public RepartidorEstadoDTO obtenerEstado(String numeroDocumento) {
        Usuario usuario = usuarioRepository.findByNumeroDocumento(numeroDocumento)
                .orElseThrow(() -> new IllegalArgumentException("No existe el usuario autenticado."));

        Integer idRepartidor = findRepartidorId(usuario.getIdUsuario());
        return buildEstado(idRepartidor);
    }

    public RepartidorEstadoDTO marcarEnRuta(String numeroDocumento) {
        Usuario usuario = usuarioRepository.findByNumeroDocumento(numeroDocumento)
                .orElseThrow(() -> new IllegalArgumentException("No existe el usuario autenticado."));

        Integer idRepartidor = findRepartidorId(usuario.getIdUsuario());
        Integer pendientes = countDeliveries(idRepartidor, "PENDIENTE_ENTREGA");
        if (pendientes == 0) {
            throw new IllegalArgumentException("No tienes entregas pendientes para iniciar ruta.");
        }

        LocalDateTime now = LocalDateTime.now();
        jdbcTemplate.update(
                "UPDATE repartidor SET estado_operativo = ?, fecha_estado_operativo = ? WHERE id_repartidor = ?",
                "EN_RUTA",
                Timestamp.valueOf(now),
                idRepartidor
        );
        jdbcTemplate.update(
                "UPDATE delivery SET estado = ? WHERE id_repartidor = ? AND UPPER(COALESCE(estado, '')) = ?",
                "EN_PROCESO_ENVIO",
                idRepartidor,
                "PENDIENTE_ENTREGA"
        );

        return buildEstado(idRepartidor);
    }

    public RepartidorEstadoDTO marcarEnBase(String numeroDocumento) {
        Usuario usuario = usuarioRepository.findByNumeroDocumento(numeroDocumento)
                .orElseThrow(() -> new IllegalArgumentException("No existe el usuario autenticado."));

        Integer idRepartidor = findRepartidorId(usuario.getIdUsuario());
        jdbcTemplate.update(
                "UPDATE repartidor SET estado_operativo = ?, fecha_estado_operativo = ? WHERE id_repartidor = ?",
                "DISPONIBLE",
                Timestamp.valueOf(LocalDateTime.now()),
                idRepartidor
        );

        return buildEstado(idRepartidor);
    }

    public void confirmarEntrega(Integer idDelivery, String codigoEntrega, String numeroDocumento) {
        if (idDelivery == null) {
            throw new IllegalArgumentException("Selecciona el delivery a confirmar.");
        }
        if (codigoEntrega == null || codigoEntrega.trim().isBlank()) {
            throw new IllegalArgumentException("Ingresa el código de entrega.");
        }

        Usuario usuario = usuarioRepository.findByNumeroDocumento(numeroDocumento)
                .orElseThrow(() -> new IllegalArgumentException("No existe el usuario autenticado."));
        Integer idRepartidor = findRepartidorId(usuario.getIdUsuario());

        Integer asignado = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM delivery WHERE id_delivery = ? AND id_repartidor = ?",
                Integer.class,
                idDelivery,
                idRepartidor
        );
        if (asignado == null || asignado == 0) {
            throw new IllegalArgumentException("Este delivery no está asignado a tu cuenta.");
        }

        DeliveryConfirmInfo delivery = jdbcTemplate.query(
                "SELECT d.id_delivery, d.id_prestamo, e.id_ejemplar, d.estado, dp.estado_entrega, COALESCE(dp.codigo_entrega, d.codigo_entrega) AS codigo_entrega, " +
                "u.correo, u.nombre, l.titulo " +
                "FROM delivery d " +
                "JOIN prestamo p ON p.id_prestamo = d.id_prestamo " +
                "JOIN usuario u ON u.id_usuario = p.id_usuario " +
                "JOIN detalle_prestamo dp ON dp.id_prestamo = p.id_prestamo " +
                "JOIN ejemplar e ON e.id_ejemplar = dp.id_ejemplar " +
                "JOIN libro l ON l.id_libro = e.id_libro " +
                "WHERE d.id_delivery = ? AND d.id_repartidor = ? " +
                "AND COALESCE(dp.codigo_entrega, d.codigo_entrega) = ?",
                rs -> rs.next()
                        ? new DeliveryConfirmInfo(
                                rs.getInt("id_delivery"),
                                rs.getInt("id_prestamo"),
                                rs.getInt("id_ejemplar"),
                                rs.getString("estado"),
                                rs.getString("estado_entrega"),
                                rs.getString("codigo_entrega"),
                                rs.getString("correo"),
                                rs.getString("nombre"),
                                rs.getString("titulo")
                        )
                        : null,
                idDelivery,
                idRepartidor,
                codigoEntrega.trim()
        );

        if (delivery == null) {
            throw new IllegalArgumentException("El código de entrega es incorrecto. Verifica el código con el usuario.");
        }

        String estado = delivery.estado() == null ? "" : delivery.estado().toUpperCase();
        if (!List.of("PENDIENTE_ENTREGA", "EN_PROCESO_ENVIO").contains(estado)) {
            throw new IllegalArgumentException("Este delivery no está pendiente de entrega.");
        }
        String estadoEntrega = delivery.estadoEntrega() == null ? "" : delivery.estadoEntrega().toUpperCase();
        if ("ENTREGADO".equals(estadoEntrega)) {
            throw new IllegalArgumentException("Este libro ya fue confirmado como entregado.");
        }

        LocalDateTime now = LocalDateTime.now();
        jdbcTemplate.update(
                "UPDATE detalle_prestamo SET estado_entrega = ?, fecha_entrega = ? WHERE id_prestamo = ? AND id_ejemplar = ?",
                "ENTREGADO",
                Timestamp.valueOf(now),
                delivery.idPrestamo(),
                delivery.idEjemplar()
        );
        Integer pendientes = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM detalle_prestamo WHERE id_prestamo = ? AND UPPER(COALESCE(estado_entrega, 'PENDIENTE_ENTREGA')) <> 'ENTREGADO'",
                Integer.class,
                delivery.idPrestamo()
        );
        boolean completo = pendientes == null || pendientes == 0;
        if (completo) {
            jdbcTemplate.update(
                    "UPDATE delivery SET estado = ?, fecha_envio = COALESCE(fecha_envio, ?), fecha_entrega = COALESCE(fecha_entrega, ?) WHERE id_delivery = ?",
                    "ENTREGADO",
                    Timestamp.valueOf(now),
                    Timestamp.valueOf(now),
                    idDelivery
            );
            jdbcTemplate.update(
                    "UPDATE prestamo SET estado = ? WHERE id_prestamo = ?",
                    "ENTREGADO",
                    delivery.idPrestamo()
            );
        } else {
            jdbcTemplate.update(
                    "UPDATE delivery SET estado = ?, fecha_envio = COALESCE(fecha_envio, ?) WHERE id_delivery = ?",
                    "EN_PROCESO_ENVIO",
                    Timestamp.valueOf(now),
                    idDelivery
            );
        }
        jdbcTemplate.update(
                "INSERT INTO prestamo_audit (id_prestamo, accion, estado_anterior, estado_nuevo, detalle, fecha) VALUES (?, ?, ?, ?, ?, ?)",
                delivery.idPrestamo(),
                "DELIVERY_ENTREGADO",
                delivery.estado(),
                completo ? "ENTREGADO" : "EN_PROCESO_ENVIO",
                "Entrega confirmada por repartidor para " + delivery.titulo() + ".",
                Timestamp.valueOf(now)
        );
        enviarCorreoEntregaConfirmada(delivery, now);
    }

    private void enviarCorreoEntregaConfirmada(DeliveryConfirmInfo delivery, LocalDateTime fechaEntrega) {
        if (delivery.correo() == null || delivery.correo().isBlank()) {
            return;
        }

        try {
            emailService.sendDeliveryDeliveredConfirmation(
                    delivery.correo(),
                    delivery.nombre(),
                    delivery.titulo(),
                    fechaEntrega.format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))
            );
        } catch (Exception ex) {
            System.out.println("No se pudo enviar correo de entrega confirmada para prestamo "
                    + delivery.idPrestamo() + ": " + ex.getMessage());
        }
    }

    private Integer findRepartidorId(Integer idUsuario) {
        Integer idRepartidor = jdbcTemplate.query(
                "SELECT id_repartidor FROM repartidor WHERE id_usuario = ? LIMIT 1",
                rs -> rs.next() ? rs.getInt("id_repartidor") : null,
                idUsuario
        );

        if (idRepartidor != null) {
            return idRepartidor;
        }

        throw new IllegalArgumentException("El usuario autenticado no esta registrado como repartidor.");
    }

    private RepartidorEstadoDTO buildEstado(Integer idRepartidor) {
        return jdbcTemplate.query(
                "SELECT id_repartidor, COALESCE(estado_operativo, 'DISPONIBLE') AS estado_operativo, fecha_estado_operativo " +
                "FROM repartidor WHERE id_repartidor = ?",
                rs -> {
                    if (!rs.next()) {
                        throw new IllegalArgumentException("No existe el repartidor seleccionado.");
                    }
                    return new RepartidorEstadoDTO(
                            rs.getInt("id_repartidor"),
                            rs.getString("estado_operativo"),
                            rs.getTimestamp("fecha_estado_operativo") == null ? null : rs.getTimestamp("fecha_estado_operativo").toLocalDateTime(),
                            countDeliveries(idRepartidor, "PENDIENTE_ENTREGA"),
                            countDeliveries(idRepartidor, "EN_PROCESO_ENVIO")
                    );
                },
                idRepartidor
        );
    }

    private Integer countDeliveries(Integer idRepartidor, String estado) {
        Integer total = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM delivery d " +
                "JOIN prestamo p ON p.id_prestamo = d.id_prestamo " +
                "WHERE d.id_repartidor = ? " +
                "AND UPPER(COALESCE(d.estado, '')) = ? " +
                "AND UPPER(COALESCE(p.estado, '')) <> 'DEVUELTO'",
                Integer.class,
                idRepartidor,
                estado
        );
        return total == null ? 0 : total;
    }

    private record DeliveryConfirmInfo(
            Integer idDelivery,
            Integer idPrestamo,
            Integer idEjemplar,
            String estado,
            String estadoEntrega,
            String codigoEntrega,
            String correo,
            String nombre,
            String titulo
    ) {
    }
}
