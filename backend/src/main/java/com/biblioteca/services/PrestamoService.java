package com.biblioteca.services;

import com.biblioteca.models.DeliveryRequest;
import com.biblioteca.models.DeliveryResponse;
import com.biblioteca.models.DevolucionRequest;
import com.biblioteca.models.DevolucionResponse;
import com.biblioteca.models.MultaResponse;
import com.biblioteca.models.MercadoPagoConfirmRequest;
import com.biblioteca.models.MercadoPagoPreferenceRequest;
import com.biblioteca.models.MercadoPagoPreferenceResponse;
import com.biblioteca.models.PagoRequest;
import com.biblioteca.models.PrestamoRequest;
import com.biblioteca.models.PrestamoResponse;
import com.biblioteca.models.PrestamoResumenResponse;
import com.biblioteca.models.Usuario;
import com.biblioteca.models.UsuarioResumen;
import com.biblioteca.repositories.UsuarioRepository;

import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.Timestamp;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import static com.biblioteca.services.StringUtils.isBlank;
import static com.biblioteca.services.StringUtils.clean;

@Service
public class PrestamoService {

    private static final Logger log = LoggerFactory.getLogger(PrestamoService.class);

    private final JdbcTemplate jdbcTemplate;
    private final UsuarioRepository usuarioRepository;
    private final EmailService emailService;
    private final NotificacionService notificacionService;
    private final MultaService multaService;
    private final PagoService pagoService;
    private final MercadoPagoService mercadoPagoService;

    public PrestamoService(JdbcTemplate jdbcTemplate, UsuarioRepository usuarioRepository,
                           EmailService emailService, NotificacionService notificacionService,
                           MultaService multaService, PagoService pagoService,
                           MercadoPagoService mercadoPagoService) {
        this.jdbcTemplate = jdbcTemplate;
        this.usuarioRepository = usuarioRepository;
        this.emailService = emailService;
        this.notificacionService = notificacionService;
        this.multaService = multaService;
        this.pagoService = pagoService;
        this.mercadoPagoService = mercadoPagoService;
    }

    @Transactional
    public PrestamoResponse solicitar(String numeroDocumento, PrestamoRequest request) {
        validate(request);

        Usuario usuario = usuarioRepository.findByNumeroDocumento(numeroDocumento)
                .orElseThrow(() -> new IllegalArgumentException("No existe el usuario autenticado."));

        if (tieneMultasPendientes(usuario.getIdUsuario())) {
            throw new IllegalArgumentException("No puedes reservar mas libros mientras tengas multas pendientes de pago.");
        }

        List<Integer> requestedBookIds = normalizeRequestedBookIds(request);
        List<LibroInfo> libros = new ArrayList<>();
        List<EjemplarInfo> ejemplares = new ArrayList<>();
        for (Integer idLibro : requestedBookIds) {
            LibroInfo libro = findLibro(idLibro);
            libros.add(libro);
            ejemplares.add(findAvailableEjemplar(libro.idLibro()));
        }

        LocalDate fechaPrestamo = request.getFechaPrestamo() == null ? LocalDate.now() : request.getFechaPrestamo();
        LocalDate fechaLimite = request.getFechaLimite();
        String tipoPrestamo = normalizeTipoPrestamo(request.getTipoPrestamo());
        DeliveryRequest deliveryRequest = "DELIVERY".equals(tipoPrestamo) ? request.getDelivery() : null;
        validateReservationDelivery(tipoPrestamo, deliveryRequest);
        LocalDateTime fechaReserva = LocalDateTime.now();
        LocalDateTime fechaExpiracion = "DELIVERY".equals(tipoPrestamo)
                ? fechaReserva.plusHours(24)
                : fechaReserva.plusHours(72);

        String grupoReserva = UUID.randomUUID().toString();
        Integer idReserva = null;
        for (int i = 0; i < ejemplares.size(); i++) {
            EjemplarInfo ejemplar = ejemplares.get(i);
            KeyHolder keyHolder = new GeneratedKeyHolder();
            jdbcTemplate.update(connection -> {
                PreparedStatement statement = connection.prepareStatement(
                        "INSERT INTO reserva (id_usuario, id_ejemplar, fecha_reserva, fecha_expiracion, fecha_prestamo, fecha_limite, tipo_prestamo, estado, " +
                        "delivery_direccion, delivery_referencia, delivery_distrito, delivery_ciudad, delivery_fecha_entrega, delivery_turno, delivery_observaciones, grupo_reserva) " +
                        "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                        Statement.RETURN_GENERATED_KEYS
                );
                statement.setInt(1, usuario.getIdUsuario());
                statement.setInt(2, ejemplar.idEjemplar());
                statement.setTimestamp(3, Timestamp.valueOf(fechaReserva));
                statement.setTimestamp(4, Timestamp.valueOf(fechaExpiracion));
                statement.setDate(5, Date.valueOf(fechaPrestamo));
                statement.setDate(6, Date.valueOf(fechaLimite));
                statement.setString(7, tipoPrestamo);
                statement.setString(8, "PENDIENTE");
                statement.setString(9, deliveryRequest == null ? null : clean(deliveryRequest.getDireccion()));
                statement.setString(10, deliveryRequest == null ? null : clean(deliveryRequest.getReferencia()));
                statement.setString(11, deliveryRequest == null ? null : clean(deliveryRequest.getDistrito()));
                statement.setString(12, deliveryRequest == null || isBlank(deliveryRequest.getCiudad()) ? null : clean(deliveryRequest.getCiudad()));
                if (deliveryRequest == null || deliveryRequest.getFechaEntrega() == null) {
                    statement.setDate(13, null);
                } else {
                    statement.setDate(13, Date.valueOf(deliveryRequest.getFechaEntrega()));
                }
                statement.setString(14, deliveryRequest == null ? null : clean(deliveryRequest.getTurnoEntrega()));
                statement.setString(15, deliveryRequest == null ? null : clean(deliveryRequest.getObservaciones()));
                statement.setString(16, grupoReserva);
                return statement;
            }, keyHolder);
            if (idReserva == null) {
                idReserva = keyHolder.getKey().intValue();
            }
            jdbcTemplate.update("UPDATE ejemplar SET estado = ? WHERE id_ejemplar = ?", "RESERVADO", ejemplar.idEjemplar());
        }

        LibroInfo firstLibro = libros.get(0);
        EjemplarInfo firstEjemplar = ejemplares.get(0);
        String tituloResumen = buildTituloResumen(libros);
        String codigoResumen = ejemplares.size() == 1
                ? firstEjemplar.codigoBarras()
                : firstEjemplar.codigoBarras() + " +" + (ejemplares.size() - 1);

        return new PrestamoResponse(
                null,
                idReserva,
                firstLibro.idLibro(),
                firstEjemplar.idEjemplar(),
                codigoResumen,
                tituloResumen,
                fechaPrestamo,
                fechaLimite,
                "PENDIENTE",
                "DELIVERY".equals(tipoPrestamo)
                        ? "Reserva delivery registrada. Paga S/ 10.00 dentro de 24 horas para mantener la solicitud activa."
                        : "Reserva registrada correctamente. Tienes 72 horas para acercarte a biblioteca y confirmar el recojo."
        );
    }

    @Transactional
    public DeliveryResponse registrarDelivery(String numeroDocumento, Integer idPrestamo, DeliveryRequest request) {
        Usuario usuario = findUsuario(numeroDocumento);
        validateDelivery(idPrestamo, request);
        PrestamoInfo prestamo = findPrestamoForUser(idPrestamo, usuario.getIdUsuario());

        if (!"DELIVERY".equalsIgnoreCase(prestamo.tipoPrestamo())) {
            throw new IllegalArgumentException("Este prestamo fue registrado como recojo en tienda.");
        }

        Integer entregas = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM delivery WHERE id_prestamo = ?",
                Integer.class,
                idPrestamo
        );
        if (entregas != null && entregas > 0) {
            throw new IllegalArgumentException("Este prestamo ya tiene una solicitud de delivery.");
        }

        Integer idDelivery = crearDelivery(usuario.getIdUsuario(), idPrestamo, request);
        return new DeliveryResponse(
                idDelivery,
                idPrestamo,
                "PENDIENTE_PAGO",
                "Delivery registrado. Queda pendiente el pago del servicio."
        );
    }

    private Integer crearDelivery(Integer idUsuario, Integer idPrestamo, DeliveryRequest request) {
        return crearDelivery(idUsuario, idPrestamo, request, "PENDIENTE_PAGO", null);
    }

    private Integer crearDelivery(Integer idUsuario, Integer idPrestamo, DeliveryRequest request, String estado) {
        return crearDelivery(idUsuario, idPrestamo, request, estado, null);
    }

    private Integer crearDelivery(Integer idUsuario, Integer idPrestamo, DeliveryRequest request, String estado, String codigoEntrega) {
        KeyHolder direccionKey = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO direccion (id_usuario, direccion, referencia, distrito, ciudad) VALUES (?, ?, ?, ?, ?)",
                    Statement.RETURN_GENERATED_KEYS
            );
            statement.setInt(1, idUsuario);
            statement.setString(2, clean(request.getDireccion()));
            statement.setString(3, buildReferencia(request));
            statement.setString(4, clean(request.getDistrito()));
            statement.setString(5, isBlank(request.getCiudad()) ? "Lima" : clean(request.getCiudad()));
            return statement;
        }, direccionKey);

        Integer idDireccion = direccionKey.getKey().intValue();
        Timestamp fechaEntrega = request.getFechaEntrega() == null
                ? null
                : Timestamp.valueOf(LocalDateTime.of(request.getFechaEntrega(), java.time.LocalTime.NOON));

        KeyHolder deliveryKey = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO delivery (id_prestamo, id_direccion, id_repartidor, fecha_envio, fecha_entrega, estado, codigo_entrega) " +
                    "VALUES (?, ?, NULL, NULL, ?, ?, ?)",
                    Statement.RETURN_GENERATED_KEYS
            );
            statement.setInt(1, idPrestamo);
            statement.setInt(2, idDireccion);
            statement.setTimestamp(3, fechaEntrega);
            statement.setString(4, estado);
            statement.setString(5, codigoEntrega);
            return statement;
        }, deliveryKey);

        return deliveryKey.getKey().intValue();
    }

    public List<PrestamoResumenResponse> listarMisPrestamos(String numeroDocumento) {
        Usuario usuario = findUsuario(numeroDocumento);
        String sql = """
            SELECT p.id_prestamo, NULL AS id_reserva, l.id_libro, e.id_ejemplar,
                   l.titulo, l.autor, e.codigo_barras, p.fecha_prestamo, p.fecha_limite, p.tipo_prestamo,
                   p.estado AS estado_prestamo, NULL AS estado_reserva,
                   NULL AS fecha_expiracion, dv.fecha_devolucion, d.id_delivery,
                   CASE WHEN UPPER(COALESCE(dp.estado_entrega, '')) = 'ENTREGADO' THEN 'ENTREGADO' ELSE d.estado END AS estado_delivery,
                   COALESCE(dp.codigo_entrega, d.codigo_entrega) AS codigo_entrega, dv.estado_libro,
                   NULL AS grupo_reserva,
                   CASE WHEN p.tipo_prestamo = 'DELIVERY' THEN 10 + (GREATEST((SELECT COUNT(*) FROM detalle_prestamo dpx WHERE dpx.id_prestamo = p.id_prestamo), 1) - 1) * 5 ELSE NULL END AS monto_delivery,
                   p.fecha_prestamo AS orden_fecha
            FROM prestamo p
            JOIN detalle_prestamo dp ON dp.id_prestamo = p.id_prestamo
            JOIN ejemplar e ON e.id_ejemplar = dp.id_ejemplar
            JOIN libro l ON l.id_libro = e.id_libro
            LEFT JOIN delivery d ON d.id_prestamo = p.id_prestamo
            LEFT JOIN devolucion dv ON dv.id_prestamo = p.id_prestamo
            WHERE p.id_usuario = ?
            UNION ALL
            SELECT NULL AS id_prestamo, r.id_reserva, l.id_libro, e.id_ejemplar,
                   l.titulo, l.autor, e.codigo_barras, r.fecha_prestamo, r.fecha_limite, r.tipo_prestamo,
                   NULL AS estado_prestamo, r.estado AS estado_reserva,
                   DATE(r.fecha_expiracion) AS fecha_expiracion, NULL AS fecha_devolucion, NULL AS id_delivery,
                   CASE WHEN r.tipo_prestamo = 'DELIVERY' THEN 'PENDIENTE_PAGO' ELSE NULL END AS estado_delivery,
                   r.codigo_entrega AS codigo_entrega, NULL AS estado_libro,
                   r.grupo_reserva AS grupo_reserva,
                   CASE WHEN r.tipo_prestamo = 'DELIVERY' THEN 10 + (GREATEST((SELECT COUNT(*) FROM reserva rg WHERE rg.grupo_reserva = r.grupo_reserva AND rg.id_usuario = r.id_usuario), 1) - 1) * 5 ELSE NULL END AS monto_delivery,
                   DATE(r.fecha_reserva) AS orden_fecha
            FROM reserva r
            JOIN ejemplar e ON e.id_ejemplar = r.id_ejemplar
            JOIN libro l ON l.id_libro = e.id_libro
            WHERE r.id_usuario = ? AND r.estado NOT IN ('CONFIRMADA', 'CANCELADA', 'VENCIDA', 'PAGADA')
            ORDER BY orden_fecha DESC, COALESCE(id_prestamo, id_reserva) DESC
        """;
        return jdbcTemplate.query(sql, this::mapLoanSummary, usuario.getIdUsuario(), usuario.getIdUsuario());
    }

    public List<PrestamoResumenResponse> buscarPrestamosPorUsuario(String numeroDocumento) {
        if (isBlank(numeroDocumento) || !numeroDocumento.trim().matches("\\d{8}")) {
            throw new IllegalArgumentException("Ingresa un DNI valido de 8 digitos.");
        }

        Usuario usuario = usuarioRepository.findByNumeroDocumento(numeroDocumento.trim())
                .orElseThrow(() -> new IllegalArgumentException("No se encontro un usuario con ese DNI."));

        return listarPrestamosPorIdUsuario(usuario.getIdUsuario());
    }

    public List<PrestamoResumenResponse> buscarPrestamosParaDevolucion(String numeroDocumento) {
        if (isBlank(numeroDocumento) || !numeroDocumento.trim().matches("\\d{8}")) {
            throw new IllegalArgumentException("Ingresa un DNI valido de 8 digitos.");
        }

        Usuario usuario = usuarioRepository.findByNumeroDocumento(numeroDocumento.trim())
                .orElseThrow(() -> new IllegalArgumentException("No se encontro un usuario con ese DNI."));

        return listarEjemplaresPendientesDevolucion(usuario.getIdUsuario());
    }

    public List<PrestamoResumenResponse> listarPrestamosDelEmpleado(String numeroDocumentoEmpleado) {
        Integer idEmpleado = findEmpleadoForUser(numeroDocumentoEmpleado);
        return jdbcTemplate.query(
                "SELECT p.id_prestamo, l.id_libro, e.id_ejemplar, l.titulo, l.autor, e.codigo_barras, " +
                "p.fecha_prestamo, p.fecha_limite, p.tipo_prestamo, p.estado AS estado_prestamo, " +
                "NULL AS grupo_reserva, " +
                "CASE WHEN p.tipo_prestamo = 'DELIVERY' THEN 10 + (GREATEST((SELECT COUNT(*) FROM detalle_prestamo dpx WHERE dpx.id_prestamo = p.id_prestamo), 1) - 1) * 5 ELSE NULL END AS monto_delivery " +
                "FROM prestamo p " +
                "JOIN detalle_prestamo dp ON dp.id_prestamo = p.id_prestamo " +
                "JOIN ejemplar e ON e.id_ejemplar = dp.id_ejemplar " +
                "JOIN libro l ON l.id_libro = e.id_libro " +
                "WHERE p.id_empleado = ? " +
                "ORDER BY p.fecha_prestamo DESC, p.id_prestamo DESC, dp.id_detalle ASC",
                this::mapLoanSummaryOnly,
                idEmpleado
        );
    }

    @Transactional
    public PrestamoResumenResponse marcarEntregado(Integer idPrestamo) {
        if (idPrestamo == null) {
            throw new IllegalArgumentException("Selecciona un prestamo para marcar como entregado.");
        }

        PrestamoEntregaInfo prestamo = findPrestamoEntrega(idPrestamo);
        if ("ENTREGADO".equalsIgnoreCase(prestamo.estado())) {
            throw new IllegalArgumentException("Este prestamo ya fue marcado como entregado.");
        }

        if ("DEVUELTO".equalsIgnoreCase(prestamo.estado())) {
            throw new IllegalArgumentException("Este prestamo ya fue devuelto.");
        }

        jdbcTemplate.update(
                "UPDATE prestamo SET estado = ? WHERE id_prestamo = ?",
                "ENTREGADO",
                idPrestamo
        );

        notificacionService.registrar(
                prestamo.idUsuario(),
                "Tu prestamo del libro \"" + prestamo.titulo() + "\" fue marcado como entregado.",
                "PRESTAMO",
                "Entrega de ejemplar - Biblioteca Nacional del Peru"
        );

        return findPrestamoResumen(idPrestamo);
    }

    @Transactional
    public PrestamoResumenResponse confirmarReserva(Integer idReserva, String numeroDocumentoEmpleado) {
        if (idReserva == null) {
            throw new IllegalArgumentException("Selecciona una reserva para confirmar.");
        }

        ReservaInfo reserva = findReservaActiva(idReserva);

        validarReservaVigenteParaConfirmar(reserva);

        if ("DELIVERY".equalsIgnoreCase(reserva.tipoPrestamo())) {
            if (!"PAGADA".equalsIgnoreCase(reserva.estado())) {
                throw new IllegalArgumentException("El usuario debe pagar el delivery antes de confirmar.");
            }
            Integer idPrestamo = jdbcTemplate.query(
                    "SELECT dp.id_prestamo FROM detalle_prestamo dp " +
                    "JOIN prestamo p ON p.id_prestamo = dp.id_prestamo " +
                    "WHERE dp.id_ejemplar = ? AND p.id_usuario = ? AND p.tipo_prestamo = 'DELIVERY' " +
                    "AND UPPER(COALESCE(p.estado, '')) IN ('PENDIENTE_ENTREGA', 'ENTREGADO') " +
                    "ORDER BY p.id_prestamo DESC LIMIT 1",
                    rs -> rs.next() ? rs.getInt("id_prestamo") : null,
                    reserva.idEjemplar(),
                    reserva.idUsuario()
            );
            if (idPrestamo == null) {
                throw new IllegalArgumentException("No se encontro el prestamo asociado a la reserva.");
            }
            List<ReservaInfo> reservasGrupo = findReservasDelGrupo(reserva);
            Integer idRepartidor = findAvailableRepartidor();
            for (ReservaInfo item : reservasGrupo) {
                jdbcTemplate.update("UPDATE reserva SET estado = ? WHERE id_reserva = ?",
                        "CONFIRMADA", item.idReserva());
                jdbcTemplate.update("UPDATE ejemplar SET estado = ? WHERE id_ejemplar = ?",
                        "PRESTADO", item.idEjemplar());
            }
            jdbcTemplate.update("UPDATE delivery SET estado = ?, id_repartidor = ? WHERE id_prestamo = ?",
                    "PENDIENTE_ENTREGA", idRepartidor, idPrestamo);
            insertLoanAudit(idPrestamo, "DELIVERY_CONFIRMADO", null, "PENDIENTE_ENTREGA",
                    "Delivery confirmado por el bibliotecario y asignado a repartidor.");
            return findPrestamoResumen(idPrestamo);
        }

        if (!"PENDIENTE".equalsIgnoreCase(reserva.estado())) {
            throw new IllegalArgumentException("Solo se pueden confirmar reservas pendientes.");
        }

        Integer idEmpleado = findEmpleadoForUser(numeroDocumentoEmpleado);
        Integer idPrestamo = crearPrestamoDesdeReserva(reserva, idEmpleado, false, "ENTREGADO");

        return findPrestamoResumen(idPrestamo);
    }

    private Integer crearPrestamoDesdeReserva(ReservaInfo reserva, Integer idEmpleado, boolean crearDelivery, String estadoDelivery) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO prestamo (id_usuario, id_empleado, fecha_prestamo, fecha_limite, tipo_prestamo, estado) " +
                    "VALUES (?, ?, ?, ?, ?, ?)",
                    Statement.RETURN_GENERATED_KEYS
            );
            statement.setInt(1, reserva.idUsuario());
            statement.setInt(2, idEmpleado);
            statement.setDate(3, Date.valueOf(reserva.fechaPrestamo()));
            statement.setDate(4, Date.valueOf(reserva.fechaLimite()));
            statement.setString(5, reserva.tipoPrestamo());
            statement.setString(6, "ENTREGADO");
            return statement;
        }, keyHolder);

        Integer idPrestamo = keyHolder.getKey().intValue();
        jdbcTemplate.update(
                "INSERT INTO detalle_prestamo (id_prestamo, id_ejemplar) VALUES (?, ?)",
                idPrestamo,
                reserva.idEjemplar()
        );
        insertLoanAudit(idPrestamo, "PRESTAMO_CREADO", null, "ENTREGADO", "Prestamo creado desde reserva confirmada.");
        if (crearDelivery) {
            crearDelivery(reserva.idUsuario(), idPrestamo, buildDeliveryRequest(reserva), estadoDelivery);
        }
        jdbcTemplate.update("UPDATE reserva SET estado = ? WHERE id_reserva = ?", "CONFIRMADA", reserva.idReserva());
        jdbcTemplate.update("UPDATE ejemplar SET estado = ? WHERE id_ejemplar = ?", "PRESTADO", reserva.idEjemplar());
        notificacionService.registrar(
                reserva.idUsuario(),
                "Tu reserva de \"" + reserva.titulo() + "\" fue confirmada y el ejemplar fue entregado.",
                "PRESTAMO",
                "Entrega de ejemplar - Biblioteca Nacional del Peru"
        );

        return idPrestamo;
    }

    @Transactional
    public PrestamoResumenResponse cancelarReserva(Integer idReserva) {
        if (idReserva == null) {
            throw new IllegalArgumentException("Selecciona una reserva para cancelar.");
        }

        ReservaInfo reserva = findReservaActiva(idReserva);
        if (!"PENDIENTE".equalsIgnoreCase(reserva.estado())) {
            throw new IllegalArgumentException("Solo se pueden cancelar reservas pendientes.");
        }

        List<ReservaInfo> reservasGrupo = findReservasDelGrupo(reserva);
        for (ReservaInfo item : reservasGrupo) {
            jdbcTemplate.update("UPDATE reserva SET estado = ? WHERE id_reserva = ?", "CANCELADA", item.idReserva());
            jdbcTemplate.update("UPDATE ejemplar SET estado = ? WHERE id_ejemplar = ?", "DISPONIBLE", item.idEjemplar());
        }
        jdbcTemplate.update(
                "INSERT INTO notificacion (id_usuario, mensaje, fecha, tipo, estado) VALUES (?, ?, NOW(), ?, ?)",
                reserva.idUsuario(),
                "Tu reserva de \"" + buildTituloReservas(reservasGrupo) + "\" fue cancelada.",
                "RESERVA",
                "NO_LEIDA"
        );

        return findReservaResumen(idReserva);
    }

    @Transactional
    public DevolucionResponse registrarDevolucion(Integer idPrestamo, DevolucionRequest request) {
        if (idPrestamo == null) {
            throw new IllegalArgumentException("Selecciona un prestamo para registrar la devolucion.");
        }

        Integer idEjemplar = request == null ? null : request.getIdEjemplar();
        DevolucionPrestamoInfo prestamo = findPrestamoForReturn(idPrestamo, idEjemplar);
        if ("DEVUELTO".equalsIgnoreCase(prestamo.estado())) {
            throw new IllegalArgumentException("Este prestamo ya fue devuelto.");
        }

        LocalDate fechaDevolucion = LocalDate.now();
        String estadoLibro = normalizeEstadoLibro(request == null ? null : request.getEstadoLibro());
        String observacion = clean(request == null ? null : request.getObservacion());

        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO devolucion (id_prestamo, id_ejemplar, fecha_devolucion, estado_libro, observacion) VALUES (?, ?, ?, ?, ?)",
                    Statement.RETURN_GENERATED_KEYS
            );
            statement.setInt(1, idPrestamo);
            statement.setInt(2, prestamo.idEjemplar());
            statement.setDate(3, Date.valueOf(fechaDevolucion));
            statement.setString(4, estadoLibro);
            statement.setString(5, observacion);
            return statement;
        }, keyHolder);

        Integer idDevolucion = keyHolder.getKey().intValue();

        String nuevoEstadoEjemplar = switch (estadoLibro) {
            case "DAÑADO" -> "DAÑADO";
            case "PERDIDO" -> "PERDIDO";
            default -> "DISPONIBLE";
        };
        jdbcTemplate.update(
                "UPDATE ejemplar SET estado = ? WHERE id_ejemplar = ?",
                nuevoEstadoEjemplar,
                prestamo.idEjemplar()
        );

        boolean prestamoCompleto = todosLosEjemplaresDevueltos(idPrestamo);
        if (prestamoCompleto) {
            jdbcTemplate.update("UPDATE prestamo SET estado = ? WHERE id_prestamo = ?", "DEVUELTO", idPrestamo);
        }

        MultaService.MultaInfo multa = multaService.generarSiCorresponde(idDevolucion, fechaDevolucion, prestamo.fechaLimite(), estadoLibro, prestamo.precioLibro());
        insertLoanAudit(
                idPrestamo,
                "DEVOLUCION_REGISTRADA",
                prestamo.estado(),
                prestamoCompleto ? "DEVUELTO" : prestamo.estado(),
                "Devolucion registrada para " + prestamo.titulo() + " (" + prestamo.codigoBarras() + ") con estado del libro: " + estadoLibro
        );
        String mensajeDevolucion = multa.generada()
                ? "Tu devolucion fue registrada y se genero una multa por " + multa.motivo() + " por S/ " + multa.monto() + "."
                : "Tu devolucion del libro \"" + prestamo.titulo() + "\" fue registrada correctamente.";
        notificacionService.registrar(
                prestamo.idUsuario(),
                mensajeDevolucion,
                "DEVOLUCION",
                "Devolucion de ejemplar - Biblioteca Nacional del Peru"
        );

        return new DevolucionResponse(
                idDevolucion,
                idPrestamo,
                fechaDevolucion,
                estadoLibro,
                multa.generada(),
                multa.monto(),
                multa.motivo(),
                multa.generada()
                        ? "Devolucion registrada. Se genero multa por " + multa.motivo() + "."
                        : "Devolucion registrada correctamente."
        );
    }

    private void validate(PrestamoRequest request) {
        if (request == null || normalizeRequestedBookIds(request).isEmpty()) {
            throw new IllegalArgumentException("Selecciona un libro para solicitar el prestamo.");
        }

        LocalDate fechaPrestamo = request.getFechaPrestamo() == null ? LocalDate.now() : request.getFechaPrestamo();
        LocalDate fechaLimite = request.getFechaLimite();
        if (fechaLimite == null) {
            throw new IllegalArgumentException("Selecciona la fecha de devolucion.");
        }

        long days = ChronoUnit.DAYS.between(fechaPrestamo, fechaLimite);
        if (days <= 0) {
            throw new IllegalArgumentException("La fecha de devolucion debe ser posterior a la fecha de prestamo.");
        }

        if (days > 30) {
            throw new IllegalArgumentException("El prestamo no puede superar 30 dias.");
        }
    }

    private List<Integer> normalizeRequestedBookIds(PrestamoRequest request) {
        if (request == null) {
            return List.of();
        }

        LinkedHashSet<Integer> ids = new LinkedHashSet<>();
        if (request.getIdLibros() != null) {
            request.getIdLibros().stream()
                    .filter(id -> id != null && id > 0)
                    .forEach(ids::add);
        }
        if (ids.isEmpty() && request.getIdLibro() != null && request.getIdLibro() > 0) {
            ids.add(request.getIdLibro());
        }

        if (ids.size() > 2) {
            throw new IllegalArgumentException("Solo puedes reservar maximo 2 libros por prestamo.");
        }
        return new ArrayList<>(ids);
    }

    private String buildTituloResumen(List<LibroInfo> libros) {
        if (libros == null || libros.isEmpty()) {
            return "Reserva de libros";
        }
        if (libros.size() == 1) {
            return libros.get(0).titulo();
        }
        return libros.get(0).titulo() + " +" + (libros.size() - 1) + " libro";
    }

    private String buildTituloReservas(List<ReservaInfo> reservas) {
        if (reservas == null || reservas.isEmpty()) {
            return "Reserva de libros";
        }
        if (reservas.size() == 1) {
            return reservas.get(0).titulo();
        }
        return reservas.get(0).titulo() + " +" + (reservas.size() - 1) + " libro";
    }

    private Usuario findUsuario(String numeroDocumento) {
        return usuarioRepository.findByNumeroDocumento(numeroDocumento)
                .orElseThrow(() -> new IllegalArgumentException("No existe el usuario autenticado."));
    }

    private boolean tieneMultasPendientes(Integer idUsuario) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM multa m " +
                "JOIN devolucion dv ON dv.id_devolucion = m.id_devolucion " +
                "JOIN prestamo p ON p.id_prestamo = dv.id_prestamo " +
                "WHERE p.id_usuario = ? AND UPPER(COALESCE(m.estado, 'PENDIENTE')) <> 'PAGADA'",
                Integer.class,
                idUsuario
        );
        return count != null && count > 0;
    }

    private void validateDelivery(Integer idPrestamo, DeliveryRequest request) {
        if (idPrestamo == null) {
            throw new IllegalArgumentException("No se encontro el prestamo para registrar delivery.");
        }

        validateReservationDelivery("DELIVERY", request);
    }

    private void validateReservationDelivery(String tipoPrestamo, DeliveryRequest request) {
        if (!"DELIVERY".equalsIgnoreCase(tipoPrestamo)) {
            return;
        }

        if (request == null || isBlank(request.getDireccion()) || isBlank(request.getDistrito())) {
            throw new IllegalArgumentException("Completa la direccion y el distrito para el delivery.");
        }
    }

    private PrestamoInfo findPrestamoForUser(Integer idPrestamo, Integer idUsuario) {
        PrestamoInfo prestamo = jdbcTemplate.query(
                "SELECT id_prestamo, tipo_prestamo FROM prestamo WHERE id_prestamo = ? AND id_usuario = ?",
                rs -> rs.next() ? new PrestamoInfo(rs.getInt("id_prestamo"), rs.getString("tipo_prestamo")) : null,
                idPrestamo,
                idUsuario
        );

        if (prestamo != null) {
            return prestamo;
        }

        throw new IllegalArgumentException("No se encontro el prestamo del usuario autenticado.");
    }

    private List<PrestamoResumenResponse> listarPrestamosPorIdUsuario(Integer idUsuario) {
        return jdbcTemplate.query(
                activitySummarySql() + "WHERE id_usuario = ? ORDER BY orden_fecha DESC, id_reserva DESC, id_prestamo DESC",
                this::mapLoanSummary,
                idUsuario
        );
    }

    private PrestamoResumenResponse findPrestamoResumen(Integer idPrestamo) {
        PrestamoResumenResponse prestamo = jdbcTemplate.query(
                activitySummarySql() + "WHERE id_prestamo = ?",
                rs -> rs.next() ? mapLoanSummary(rs, 0) : null,
                idPrestamo
        );

        if (prestamo != null) {
            return prestamo;
        }

        throw new IllegalArgumentException("No se encontro el prestamo.");
    }

    private PrestamoResumenResponse findReservaResumen(Integer idReserva) {
        PrestamoResumenResponse reserva = jdbcTemplate.query(
                activitySummarySql() + "WHERE id_reserva = ?",
                rs -> rs.next() ? mapLoanSummary(rs, 0) : null,
                idReserva
        );

        if (reserva != null) {
            return reserva;
        }

        throw new IllegalArgumentException("No se encontro la reserva.");
    }

    private PrestamoEntregaInfo findPrestamoEntrega(Integer idPrestamo) {
        PrestamoEntregaInfo prestamo = jdbcTemplate.query(
                "SELECT p.id_prestamo, p.id_usuario, p.estado, l.titulo " +
                "FROM prestamo p " +
                "JOIN detalle_prestamo dp ON dp.id_prestamo = p.id_prestamo " +
                "JOIN ejemplar e ON e.id_ejemplar = dp.id_ejemplar " +
                "JOIN libro l ON l.id_libro = e.id_libro " +
                "WHERE p.id_prestamo = ?",
                rs -> rs.next()
                        ? new PrestamoEntregaInfo(
                                rs.getInt("id_prestamo"),
                                rs.getInt("id_usuario"),
                                rs.getString("estado"),
                                rs.getString("titulo")
                        )
                        : null,
                idPrestamo
        );

        if (prestamo != null) {
            return prestamo;
        }

        throw new IllegalArgumentException("No se encontro el prestamo para entregar.");
    }

    private DevolucionPrestamoInfo findPrestamoForReturn(Integer idPrestamo, Integer idEjemplar) {
        if (idEjemplar == null) {
            Integer pendientes = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM detalle_prestamo dp " +
                    "LEFT JOIN devolucion dv ON dv.id_prestamo = dp.id_prestamo AND (dv.id_ejemplar = dp.id_ejemplar OR dv.id_ejemplar IS NULL) " +
                    "WHERE dp.id_prestamo = ? AND dv.id_devolucion IS NULL",
                    Integer.class,
                    idPrestamo
            );
            if (pendientes != null && pendientes > 1) {
                throw new IllegalArgumentException("Selecciona el ejemplar exacto que se esta devolviendo.");
            }

            idEjemplar = jdbcTemplate.query(
                    "SELECT dp.id_ejemplar FROM detalle_prestamo dp " +
                    "LEFT JOIN devolucion dv ON dv.id_prestamo = dp.id_prestamo AND (dv.id_ejemplar = dp.id_ejemplar OR dv.id_ejemplar IS NULL) " +
                    "WHERE dp.id_prestamo = ? AND dv.id_devolucion IS NULL LIMIT 1",
                    rs -> rs.next() ? rs.getInt("id_ejemplar") : null,
                    idPrestamo
            );
        }

        DevolucionPrestamoInfo prestamo = jdbcTemplate.query(
                "SELECT p.id_prestamo, p.id_usuario, p.fecha_limite, p.estado, l.titulo, e.codigo_barras, e.id_ejemplar, COALESCE(l.precio, 0) AS precio " +
                "FROM prestamo p " +
                "JOIN detalle_prestamo dp ON dp.id_prestamo = p.id_prestamo " +
                "JOIN ejemplar e ON e.id_ejemplar = dp.id_ejemplar " +
                "JOIN libro l ON l.id_libro = e.id_libro " +
                "LEFT JOIN devolucion dv ON dv.id_prestamo = p.id_prestamo AND (dv.id_ejemplar = e.id_ejemplar OR dv.id_ejemplar IS NULL) " +
                "WHERE p.id_prestamo = ? AND e.id_ejemplar = ? AND dv.id_devolucion IS NULL",
                rs -> rs.next()
                        ? new DevolucionPrestamoInfo(
                                rs.getInt("id_prestamo"),
                                rs.getInt("id_usuario"),
                                rs.getDate("fecha_limite") == null ? LocalDate.now() : rs.getDate("fecha_limite").toLocalDate(),
                                rs.getString("estado"),
                                rs.getString("titulo"),
                                rs.getString("codigo_barras"),
                                rs.getInt("id_ejemplar"),
                                rs.getBigDecimal("precio")
                        )
                        : null,
                idPrestamo,
                idEjemplar
        );

        if (prestamo != null) {
            return prestamo;
        }

        throw new IllegalArgumentException("No se encontro el ejemplar pendiente de devolucion para este prestamo.");
    }

    private boolean todosLosEjemplaresDevueltos(Integer idPrestamo) {
        Integer pendientes = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM detalle_prestamo dp " +
                "LEFT JOIN devolucion dv ON dv.id_prestamo = dp.id_prestamo AND (dv.id_ejemplar = dp.id_ejemplar OR dv.id_ejemplar IS NULL) " +
                "WHERE dp.id_prestamo = ? AND dv.id_devolucion IS NULL",
                Integer.class,
                idPrestamo
        );
        return pendientes == null || pendientes == 0;
    }

    private List<PrestamoResumenResponse> listarEjemplaresPendientesDevolucion(Integer idUsuario) {
        return jdbcTemplate.query(
                "SELECT p.id_prestamo, NULL AS id_reserva, l.id_libro, e.id_ejemplar, l.titulo, l.autor, e.codigo_barras, " +
                "p.fecha_prestamo, p.fecha_limite, p.tipo_prestamo, p.estado AS estado_prestamo, NULL AS estado_reserva, " +
                "NULL AS fecha_expiracion, NULL AS fecha_devolucion, d.id_delivery, CASE WHEN UPPER(COALESCE(dp.estado_entrega, '')) = 'ENTREGADO' THEN 'ENTREGADO' ELSE d.estado END AS estado_delivery, COALESCE(dp.codigo_entrega, d.codigo_entrega) AS codigo_entrega, NULL AS estado_libro, NULL AS grupo_reserva, " +
                "CASE WHEN p.tipo_prestamo = 'DELIVERY' THEN 10 + (GREATEST((SELECT COUNT(*) FROM detalle_prestamo dpx WHERE dpx.id_prestamo = p.id_prestamo), 1) - 1) * 5 ELSE NULL END AS monto_delivery " +
                "FROM prestamo p " +
                "JOIN detalle_prestamo dp ON dp.id_prestamo = p.id_prestamo " +
                "JOIN ejemplar e ON e.id_ejemplar = dp.id_ejemplar " +
                "JOIN libro l ON l.id_libro = e.id_libro " +
                "LEFT JOIN delivery d ON d.id_prestamo = p.id_prestamo " +
                "LEFT JOIN devolucion dv ON dv.id_prestamo = p.id_prestamo AND (dv.id_ejemplar = e.id_ejemplar OR dv.id_ejemplar IS NULL) " +
                "WHERE p.id_usuario = ? AND p.estado NOT IN ('DEVUELTO', 'CANCELADO') AND dv.id_devolucion IS NULL " +
                "ORDER BY p.fecha_limite ASC, p.id_prestamo DESC, dp.id_detalle ASC",
                this::mapLoanSummaryOnly,
                idUsuario
        );
    }

    private String activitySummarySql() {
        return "SELECT * FROM (" +
                "SELECT p.id_prestamo, NULL AS id_reserva, p.id_usuario, p.id_empleado, MIN(l.id_libro) AS id_libro, MIN(e.id_ejemplar) AS id_ejemplar, " +
                "GROUP_CONCAT(l.titulo ORDER BY dp.id_detalle SEPARATOR ' / ') AS titulo, " +
                "CASE WHEN COUNT(DISTINCT l.autor) = 1 THEN MIN(l.autor) ELSE 'Autores varios' END AS autor, " +
                "GROUP_CONCAT(e.codigo_barras ORDER BY dp.id_detalle SEPARATOR ' / ') AS codigo_barras, " +
                "p.fecha_prestamo, p.fecha_limite, p.tipo_prestamo, p.estado AS estado_prestamo, " +
                "NULL AS estado_reserva, NULL AS fecha_expiracion, dv.fecha_devolucion, d.id_delivery, d.estado AS estado_delivery, COALESCE(MIN(dp.codigo_entrega), d.codigo_entrega) AS codigo_entrega, dv.estado_libro, NULL AS grupo_reserva, " +
                "CASE WHEN p.tipo_prestamo = 'DELIVERY' THEN 10 + (GREATEST(COUNT(DISTINCT dp.id_detalle), 1) - 1) * 5 ELSE NULL END AS monto_delivery, p.fecha_prestamo AS orden_fecha " +
                "FROM prestamo p " +
                "JOIN detalle_prestamo dp ON dp.id_prestamo = p.id_prestamo " +
                "JOIN ejemplar e ON e.id_ejemplar = dp.id_ejemplar " +
                "JOIN libro l ON l.id_libro = e.id_libro " +
                "LEFT JOIN delivery d ON d.id_prestamo = p.id_prestamo " +
                "LEFT JOIN (SELECT id_prestamo, MAX(fecha_devolucion) AS fecha_devolucion, GROUP_CONCAT(DISTINCT estado_libro ORDER BY estado_libro SEPARATOR ', ') AS estado_libro FROM devolucion GROUP BY id_prestamo) dv ON dv.id_prestamo = p.id_prestamo " +
                "GROUP BY p.id_prestamo, p.id_usuario, p.id_empleado, p.fecha_prestamo, p.fecha_limite, p.tipo_prestamo, p.estado, dv.fecha_devolucion, d.id_delivery, d.estado, d.codigo_entrega, dv.estado_libro " +
                "UNION ALL " +
                "SELECT NULL AS id_prestamo, r.id_reserva, r.id_usuario, NULL AS id_empleado, l.id_libro, e.id_ejemplar, l.titulo, l.autor, e.codigo_barras, " +
                "r.fecha_prestamo, r.fecha_limite, r.tipo_prestamo, NULL AS estado_prestamo, " +
                "r.estado AS estado_reserva, DATE(r.fecha_expiracion) AS fecha_expiracion, NULL AS fecha_devolucion, NULL AS id_delivery, " +
                "CASE WHEN r.tipo_prestamo = 'DELIVERY' THEN 'PENDIENTE_PAGO' ELSE NULL END AS estado_delivery, r.codigo_entrega AS codigo_entrega, NULL AS estado_libro, r.grupo_reserva AS grupo_reserva, " +
                "CASE WHEN r.tipo_prestamo = 'DELIVERY' THEN 10 + (GREATEST((SELECT COUNT(*) FROM reserva rg WHERE rg.grupo_reserva = r.grupo_reserva AND rg.id_usuario = r.id_usuario), 1) - 1) * 5 ELSE NULL END AS monto_delivery, DATE(r.fecha_reserva) AS orden_fecha " +
                "FROM reserva r " +
                "JOIN ejemplar e ON e.id_ejemplar = r.id_ejemplar " +
                "JOIN libro l ON l.id_libro = e.id_libro " +
                ") actividad ";
    }

    private PrestamoResumenResponse mapLoanSummary(java.sql.ResultSet rs, int rowNum) throws java.sql.SQLException {
        return new PrestamoResumenResponse(
                (Integer) rs.getObject("id_prestamo"),
                (Integer) rs.getObject("id_reserva"),
                rs.getInt("id_libro"),
                rs.getInt("id_ejemplar"),
                rs.getString("titulo"),
                rs.getString("autor"),
                rs.getString("codigo_barras"),
                rs.getDate("fecha_prestamo") == null ? null : rs.getDate("fecha_prestamo").toLocalDate(),
                rs.getDate("fecha_limite") == null ? null : rs.getDate("fecha_limite").toLocalDate(),
                rs.getString("tipo_prestamo"),
                rs.getString("estado_prestamo"),
                rs.getString("estado_reserva"),
                rs.getDate("fecha_expiracion") == null ? null : rs.getDate("fecha_expiracion").toLocalDate(),
                rs.getDate("fecha_devolucion") == null ? null : rs.getDate("fecha_devolucion").toLocalDate(),
                (Integer) rs.getObject("id_delivery"),
                rs.getString("estado_delivery"),
                rs.getString("codigo_entrega"),
                rs.getString("estado_libro"),
                rs.getString("grupo_reserva"),
                rs.getBigDecimal("monto_delivery")
        );
    }

    private PrestamoResumenResponse mapLoanSummaryOnly(java.sql.ResultSet rs, int rowNum) throws java.sql.SQLException {
        return new PrestamoResumenResponse(
                (Integer) rs.getObject("id_prestamo"),
                null,
                rs.getInt("id_libro"),
                rs.getInt("id_ejemplar"),
                rs.getString("titulo"),
                rs.getString("autor"),
                rs.getString("codigo_barras"),
                rs.getDate("fecha_prestamo") == null ? null : rs.getDate("fecha_prestamo").toLocalDate(),
                rs.getDate("fecha_limite") == null ? null : rs.getDate("fecha_limite").toLocalDate(),
                rs.getString("tipo_prestamo"),
                rs.getString("estado_prestamo"),
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                rs.getString("grupo_reserva"),
                rs.getBigDecimal("monto_delivery")
        );
    }

    private ReservaInfo findReservaActiva(Integer idReserva) {
        ReservaInfo reserva = jdbcTemplate.query(
                "SELECT r.id_reserva, r.id_usuario, r.id_ejemplar, r.fecha_expiracion, r.fecha_prestamo, r.fecha_limite, r.tipo_prestamo, r.estado, l.titulo, r.grupo_reserva, " +
                "r.delivery_direccion, r.delivery_referencia, r.delivery_distrito, r.delivery_ciudad, r.delivery_fecha_entrega, r.delivery_turno, r.delivery_observaciones " +
                "FROM reserva r " +
                "JOIN ejemplar e ON e.id_ejemplar = r.id_ejemplar " +
                "JOIN libro l ON l.id_libro = e.id_libro " +
                "WHERE r.id_reserva = ?",
                rs -> rs.next()
                        ? new ReservaInfo(
                                rs.getInt("id_reserva"),
                                rs.getInt("id_usuario"),
                                rs.getInt("id_ejemplar"),
                                rs.getTimestamp("fecha_expiracion") == null ? null : rs.getTimestamp("fecha_expiracion").toLocalDateTime(),
                                rs.getDate("fecha_prestamo") == null ? LocalDate.now() : rs.getDate("fecha_prestamo").toLocalDate(),
                                rs.getDate("fecha_limite") == null ? LocalDate.now().plusDays(7) : rs.getDate("fecha_limite").toLocalDate(),
                                rs.getString("tipo_prestamo"),
                                rs.getString("estado"),
                                rs.getString("titulo"),
                                rs.getString("grupo_reserva"),
                                rs.getString("delivery_direccion"),
                                rs.getString("delivery_referencia"),
                                rs.getString("delivery_distrito"),
                                rs.getString("delivery_ciudad"),
                                rs.getDate("delivery_fecha_entrega") == null ? null : rs.getDate("delivery_fecha_entrega").toLocalDate(),
                                rs.getString("delivery_turno"),
                                rs.getString("delivery_observaciones")
                        )
                        : null,
                idReserva
        );

        if (reserva != null) {
            return reserva;
        }

        throw new IllegalArgumentException("No se encontro la reserva.");
    }

    private List<ReservaInfo> findReservasDelGrupo(ReservaInfo reserva) {
        if (reserva.grupoReserva() == null || reserva.grupoReserva().isBlank()) {
            return List.of(reserva);
        }

        return jdbcTemplate.query(
                "SELECT r.id_reserva, r.id_usuario, r.id_ejemplar, r.fecha_expiracion, r.fecha_prestamo, r.fecha_limite, r.tipo_prestamo, r.estado, l.titulo, r.grupo_reserva, " +
                "r.delivery_direccion, r.delivery_referencia, r.delivery_distrito, r.delivery_ciudad, r.delivery_fecha_entrega, r.delivery_turno, r.delivery_observaciones " +
                "FROM reserva r " +
                "JOIN ejemplar e ON e.id_ejemplar = r.id_ejemplar " +
                "JOIN libro l ON l.id_libro = e.id_libro " +
                "WHERE r.grupo_reserva = ? AND r.id_usuario = ? " +
                "ORDER BY r.id_reserva",
                (rs, rowNum) -> new ReservaInfo(
                        rs.getInt("id_reserva"),
                        rs.getInt("id_usuario"),
                        rs.getInt("id_ejemplar"),
                        rs.getTimestamp("fecha_expiracion") == null ? null : rs.getTimestamp("fecha_expiracion").toLocalDateTime(),
                        rs.getDate("fecha_prestamo") == null ? LocalDate.now() : rs.getDate("fecha_prestamo").toLocalDate(),
                        rs.getDate("fecha_limite") == null ? LocalDate.now().plusDays(7) : rs.getDate("fecha_limite").toLocalDate(),
                        rs.getString("tipo_prestamo"),
                        rs.getString("estado"),
                        rs.getString("titulo"),
                        rs.getString("grupo_reserva"),
                        rs.getString("delivery_direccion"),
                        rs.getString("delivery_referencia"),
                        rs.getString("delivery_distrito"),
                        rs.getString("delivery_ciudad"),
                        rs.getDate("delivery_fecha_entrega") == null ? null : rs.getDate("delivery_fecha_entrega").toLocalDate(),
                        rs.getString("delivery_turno"),
                        rs.getString("delivery_observaciones")
                ),
                reserva.grupoReserva(),
                reserva.idUsuario()
        );
    }

    private LibroInfo findLibro(Integer idLibro) {
        return jdbcTemplate.query(
                "SELECT id_libro, titulo FROM libro WHERE id_libro = ?",
                rs -> {
                    if (!rs.next()) {
                        throw new IllegalArgumentException("No existe el libro seleccionado.");
                    }
                    return new LibroInfo(
                            rs.getInt("id_libro"),
                            rs.getString("titulo")
                    );
                },
                idLibro
        );
    }

    private Integer findEmpleadoForLoan() {
        return jdbcTemplate.query(
                "SELECT id_empleado FROM empleado ORDER BY id_empleado LIMIT 1",
                rs -> {
                    if (!rs.next()) {
                        throw new IllegalArgumentException("No hay empleados registrados para atender prestamos.");
                    }
                    return rs.getInt("id_empleado");
                }
        );
    }

    private Integer findEmpleadoForUser(String numeroDocumentoEmpleado) {
        Usuario empleado = findUsuario(numeroDocumentoEmpleado);
        Integer idEmpleado = jdbcTemplate.query(
                "SELECT id_empleado FROM empleado WHERE id_usuario = ? LIMIT 1",
                rs -> rs.next() ? rs.getInt("id_empleado") : null,
                empleado.getIdUsuario()
        );

        if (idEmpleado != null) {
            return idEmpleado;
        }

        throw new IllegalArgumentException("El usuario autenticado no esta registrado como empleado.");
    }

    private Integer findAvailableRepartidor() {
        Integer idRepartidor = jdbcTemplate.query(
                "SELECT r.id_repartidor FROM repartidor r " +
                "WHERE r.id_usuario IS NOT NULL " +
                "AND UPPER(COALESCE(r.estado_operativo, 'DISPONIBLE')) = 'DISPONIBLE' " +
                "ORDER BY (" +
                "   SELECT COUNT(*) FROM delivery d " +
                "   WHERE d.id_repartidor = r.id_repartidor " +
                "   AND DATE(COALESCE(d.fecha_entrega, d.fecha_envio, CURRENT_DATE)) = CURRENT_DATE " +
                "   AND UPPER(COALESCE(d.estado, '')) IN ('PENDIENTE_ENTREGA', 'EN_PROCESO_ENVIO')" +
                ") ASC, r.id_repartidor ASC LIMIT 1",
                rs -> rs.next() ? rs.getInt("id_repartidor") : null
        );

        if (idRepartidor != null) {
            return idRepartidor;
        }

        throw new IllegalArgumentException("No hay repartidores disponibles para asignar el delivery.");
    }

    private void validarReservaVigenteParaConfirmar(ReservaInfo reserva) {
        if (reserva.fechaExpiracion() == null || !LocalDateTime.now().isAfter(reserva.fechaExpiracion())) {
            return;
        }

        if ("DELIVERY".equalsIgnoreCase(reserva.tipoPrestamo()) && "PAGADA".equalsIgnoreCase(reserva.estado())) {
            LocalDateTime vencimientoPorPago = findReservaDeliveryPaidUntil(reserva.idReserva());
            if (vencimientoPorPago != null && !LocalDateTime.now().isAfter(vencimientoPorPago)) {
                jdbcTemplate.update(
                        "UPDATE reserva SET fecha_expiracion = ? WHERE id_reserva = ?",
                        Timestamp.valueOf(vencimientoPorPago),
                        reserva.idReserva()
                );
                return;
            }
        }

        jdbcTemplate.update("UPDATE reserva SET estado = ? WHERE id_reserva = ?", "VENCIDA", reserva.idReserva());
        jdbcTemplate.update("UPDATE ejemplar SET estado = ? WHERE id_ejemplar = ?", "DISPONIBLE", reserva.idEjemplar());
        throw new IllegalArgumentException("La reserva esta vencida. El ejemplar vuelve a estar disponible.");
    }

    private LocalDateTime findReservaDeliveryPaidUntil(Integer idReserva) {
        return jdbcTemplate.query(
                "SELECT MAX(fecha_pago) AS fecha_pago FROM pago WHERE id_reserva = ? AND UPPER(COALESCE(estado, 'COMPLETADO')) = 'COMPLETADO'",
                rs -> {
                    if (!rs.next() || rs.getTimestamp("fecha_pago") == null) {
                        return null;
                    }
                    return rs.getTimestamp("fecha_pago").toLocalDateTime().plusDays(7);
                },
                idReserva
        );
    }

    private EjemplarInfo findAvailableEjemplar(Integer idLibro) {
        EjemplarInfo ejemplar = jdbcTemplate.query(
                "SELECT id_ejemplar, codigo_barras FROM ejemplar WHERE id_libro = ? AND UPPER(COALESCE(estado, 'DISPONIBLE')) = 'DISPONIBLE' ORDER BY id_ejemplar LIMIT 1",
                rs -> rs.next() ? new EjemplarInfo(rs.getInt("id_ejemplar"), rs.getString("codigo_barras")) : null,
                idLibro
        );

        if (ejemplar != null) {
            return ejemplar;
        }

        throw new IllegalArgumentException("No hay ejemplares disponibles para este libro. Registra copias desde el panel de empleado.");
    }

    private String buildReferencia(DeliveryRequest request) {
        StringBuilder builder = new StringBuilder();
        if (!isBlank(request.getReferencia())) {
            builder.append(clean(request.getReferencia()));
        }
        if (!isBlank(request.getTurnoEntrega())) {
            if (builder.length() > 0) {
                builder.append(" | ");
            }
            builder.append("Turno: ").append(clean(request.getTurnoEntrega()));
        }
        if (!isBlank(request.getObservaciones())) {
            if (builder.length() > 0) {
                builder.append(" | ");
            }
            builder.append("Obs: ").append(clean(request.getObservaciones()));
        }
        return builder.length() == 0 ? null : builder.toString();
    }

    private DeliveryRequest buildDeliveryRequest(ReservaInfo reserva) {
        DeliveryRequest request = new DeliveryRequest();
        request.setDireccion(reserva.deliveryDireccion());
        request.setReferencia(reserva.deliveryReferencia());
        request.setDistrito(reserva.deliveryDistrito());
        request.setCiudad(reserva.deliveryCiudad());
        request.setFechaEntrega(reserva.deliveryFechaEntrega());
        request.setTurnoEntrega(reserva.deliveryTurno());
        request.setObservaciones(reserva.deliveryObservaciones());
        validateReservationDelivery(reserva.tipoPrestamo(), request);
        return request;
    }

    private String normalizeTipoPrestamo(String value) {
        String tipoPrestamo = isBlank(value) ? "RECOJO_TIENDA" : value.trim().toUpperCase();
        if (!tipoPrestamo.equals("RECOJO_TIENDA") && !tipoPrestamo.equals("DELIVERY")) {
            throw new IllegalArgumentException("Selecciona recojo en tienda o delivery.");
        }
        return tipoPrestamo;
    }

    private String normalizeEstadoLibro(String value) {
        String estadoLibro = isBlank(value) ? "BUENO" : value.trim().toUpperCase();
        if (!List.of("BUENO", "ATRASADO", "DANADO", "DAÑADO", "PERDIDO").contains(estadoLibro)) {
            throw new IllegalArgumentException("Selecciona BUENO, ATRASADO, DAÑADO o PERDIDO como estado del libro.");
        }
        return "DANADO".equals(estadoLibro) ? "DAÑADO" : estadoLibro;
    }

    public List<UsuarioResumen> listarUsuariosConReservasActivas() {
        String sql = """
            SELECT DISTINCT u.id_usuario, u.numero_documento, u.nombre, u.apellido
            FROM reserva r
            JOIN usuario u ON u.id_usuario = r.id_usuario
            WHERE r.estado IN ('PENDIENTE', 'PAGADA')
            ORDER BY u.apellido, u.nombre
        """;
        return jdbcTemplate.query(sql, (rs, rowNum) -> {
            Integer id = rs.getInt("id_usuario");
            String doc = rs.getString("numero_documento");
            String nom = rs.getString("nombre");
            String ape = rs.getString("apellido");
            return new UsuarioResumen(id, doc, nom, ape);
        });
    }

    public int contarPrestamosActivos() {
        String sql = "SELECT COUNT(*) FROM prestamo WHERE estado = 'ENTREGADO'";
        Integer count = jdbcTemplate.queryForObject(sql, Integer.class);
        return count != null ? count : 0;
    }

    public List<UsuarioResumen> listarUsuariosConPrestamosActivos() {
        String sql = """
            SELECT DISTINCT u.id_usuario, u.numero_documento, u.nombre, u.apellido
            FROM prestamo p
            JOIN usuario u ON u.id_usuario = p.id_usuario
            WHERE p.estado = 'ENTREGADO'
            ORDER BY u.apellido, u.nombre
        """;
        return jdbcTemplate.query(sql, (rs, rowNum) -> {
            Integer id = rs.getInt("id_usuario");
            String doc = rs.getString("numero_documento");
            String nom = rs.getString("nombre");
            String ape = rs.getString("apellido");
            return new UsuarioResumen(id, doc, nom, ape);
        });
    }

    public List<MultaResponse> listarMultas() {
        return jdbcTemplate.query(multasSql() + " ORDER BY m.id_multa DESC", this::mapMulta);
    }

    public List<MultaResponse> listarMisMultas(String numeroDocumento) {
        Usuario usuario = findUsuario(numeroDocumento);
        return jdbcTemplate.query(
                multasSql() + " WHERE p.id_usuario = ? ORDER BY m.id_multa DESC",
                this::mapMulta,
                usuario.getIdUsuario()
        );
    }

    public MercadoPagoPreferenceResponse crearPreferenciaMercadoPago(MercadoPagoPreferenceRequest request, String numeroDocumento) {
        if (request == null || isBlank(request.getTipo()) || request.getIdReferencia() == null) {
            throw new IllegalArgumentException("Selecciona el pago que deseas realizar.");
        }

        Usuario usuario = findUsuario(numeroDocumento);
        PagoObjetivo objetivo = resolverPagoObjetivo(request.getTipo(), request.getIdReferencia(), usuario);
        String externalReference = String.join("-",
                "BNP",
                objetivo.tipo(),
                String.valueOf(objetivo.idReferencia()),
                String.valueOf(usuario.getIdUsuario()),
                String.valueOf(System.currentTimeMillis())
        );

        return mercadoPagoService.crearPreferencia(
                objetivo.titulo(),
                objetivo.monto(),
                externalReference,
                usuario.getEmail()
        );
    }

    @Transactional
    public void confirmarPagoMercadoPago(MercadoPagoConfirmRequest request, String numeroDocumento) {
        if (request == null) {
            throw new IllegalArgumentException("No se recibieron datos del pago de Mercado Pago.");
        }

        String externalReference = request.getExternalReference();
        String paymentId = request.getPaymentId();
        String status = !isBlank(request.getStatus()) ? request.getStatus() : request.getCollectionStatus();

        if (isBlank(externalReference) && !isBlank(paymentId)) {
            MercadoPagoService.MercadoPagoPaymentInfo paymentInfo = mercadoPagoService.consultarPago(paymentId);
            externalReference = paymentInfo.externalReference();
            status = paymentInfo.status();
        }

        if (isBlank(externalReference)) {
            throw new IllegalArgumentException("No se pudo obtener la referencia del pago de Mercado Pago.");
        }

        if (isBlank(status) && !isBlank(externalReference)) {
            MercadoPagoService.MercadoPagoPaymentInfo paymentInfo = mercadoPagoService.consultarPagoAprobadoPorReferencia(externalReference);
            if (paymentInfo != null) {
                paymentId = paymentInfo.id();
                status = paymentInfo.status();
            }
        }

        if (!"approved".equalsIgnoreCase(status) && !"success".equalsIgnoreCase(status)) {
            throw new IllegalArgumentException("El pago no fue aprobado por Mercado Pago.");
        }

        Usuario usuario = findUsuario(numeroDocumento);
        PagoReferencia referencia = parseMercadoPagoReference(externalReference);
        if (!usuario.getIdUsuario().equals(referencia.idUsuario())) {
            throw new IllegalArgumentException("La referencia de pago no corresponde al usuario autenticado.");
        }

        PagoRequest pagoRequest = new PagoRequest();
        pagoRequest.setMetodoPago("MERCADO_PAGO");
        pagoRequest.setMercadoPagoPaymentId(paymentId);

        if ("MULTA".equals(referencia.tipo())) {
            pagarMulta(referencia.idReferencia(), pagoRequest, numeroDocumento);
            return;
        }

        if ("DELIVERY".equals(referencia.tipo())) {
            pagarDelivery(referencia.idReferencia(), pagoRequest, numeroDocumento);
            return;
        }

        if ("RESERVA_DELIVERY".equals(referencia.tipo())) {
            pagarDeliveryReserva(referencia.idReferencia(), pagoRequest, numeroDocumento);
            return;
        }

        throw new IllegalArgumentException("Tipo de pago de Mercado Pago no soportado.");
    }

    @Transactional
    public MultaResponse pagarMulta(Integer idMulta, PagoRequest request, String numeroDocumento) {
        if (idMulta == null) {
            throw new IllegalArgumentException("Selecciona una multa para pagar.");
        }

        if (request == null) {
            request = new PagoRequest();
        }

        Usuario usuario = findUsuario(numeroDocumento);
        int updated = jdbcTemplate.update(
                "UPDATE multa m " +
                "JOIN devolucion dv ON dv.id_devolucion = m.id_devolucion " +
                "JOIN prestamo p ON p.id_prestamo = dv.id_prestamo " +
                "SET m.estado = ? " +
                "WHERE m.id_multa = ? AND p.id_usuario = ? AND UPPER(COALESCE(m.estado, 'PENDIENTE')) <> 'PAGADA'",
                "PAGADA",
                idMulta,
                usuario.getIdUsuario()
        );

        if (updated == 0) {
            throw new IllegalArgumentException("No se encontro una multa pendiente para pagar.");
        }

        MultaResponse multa = findMultaForUser(idMulta, usuario.getIdUsuario());
        request.setTipo("MULTA");
        request.setIdReferencia(idMulta);
        pagoService.procesarPago(usuario.getIdUsuario(), "MULTA", idMulta, multa.getMonto(), request);
        enviarCorreoPagoMulta(usuario, multa, request);
        return multa;
    }

    @Transactional
    public PrestamoResumenResponse pagarDelivery(Integer idDelivery, PagoRequest request, String numeroDocumento) {
        if (idDelivery == null) {
            throw new IllegalArgumentException("Selecciona un delivery para pagar.");
        }

        Usuario usuario = findUsuario(numeroDocumento);
        DeliveryPaymentInfo delivery = jdbcTemplate.query(
                "SELECT d.id_prestamo, l.titulo FROM delivery d " +
                "JOIN prestamo p ON p.id_prestamo = d.id_prestamo " +
                "JOIN detalle_prestamo dp ON dp.id_prestamo = p.id_prestamo " +
                "JOIN ejemplar e ON e.id_ejemplar = dp.id_ejemplar " +
                "JOIN libro l ON l.id_libro = e.id_libro " +
                "WHERE d.id_delivery = ? AND p.id_usuario = ?",
                rs -> rs.next() ? new DeliveryPaymentInfo(rs.getInt("id_prestamo"), rs.getString("titulo")) : null,
                idDelivery,
                usuario.getIdUsuario()
        );

        if (delivery == null) {
            throw new IllegalArgumentException("No se encontro un delivery pendiente para pagar.");
        }

        String codigoEntrega = generateDeliveryCode();
        int updated = jdbcTemplate.update(
                "UPDATE delivery SET estado = ?, codigo_entrega = ? WHERE id_delivery = ? AND UPPER(COALESCE(estado, 'PENDIENTE_PAGO')) = ?",
                "PAGADO",
                codigoEntrega,
                idDelivery,
                "PENDIENTE_PAGO"
        );

        if (updated == 0) {
            throw new IllegalArgumentException("Este delivery no esta pendiente de pago.");
        }

        request.setTipo("DELIVERY");
        request.setIdReferencia(idDelivery);
        pagoService.procesarPago(usuario.getIdUsuario(), "DELIVERY", idDelivery, new BigDecimal("10.00"), request);
        enviarCodigoEntrega(usuario, delivery.titulo(), codigoEntrega);
        return findPrestamoResumen(delivery.idPrestamo());
    }

    @Transactional
    public void pagarDeliveryReserva(Integer idReserva, PagoRequest request, String numeroDocumento) {
        if (idReserva == null) {
            throw new IllegalArgumentException("Selecciona una reserva delivery para pagar.");
        }

        Usuario usuario = findUsuario(numeroDocumento);
        ReservaInfo reserva = findReservaActiva(idReserva);

        if (!reserva.idUsuario().equals(usuario.getIdUsuario())) {
            throw new IllegalArgumentException("No se encontro una reserva delivery pendiente para pagar.");
        }

        if (!"PENDIENTE".equalsIgnoreCase(reserva.estado()) || !"DELIVERY".equalsIgnoreCase(reserva.tipoPrestamo())) {
            throw new IllegalArgumentException("Solo puedes pagar reservas delivery pendientes.");
        }
        List<ReservaInfo> reservasGrupo = findReservasDelGrupo(reserva);
        for (ReservaInfo item : reservasGrupo) {
            if (!"PENDIENTE".equalsIgnoreCase(item.estado()) || !"DELIVERY".equalsIgnoreCase(item.tipoPrestamo())) {
                throw new IllegalArgumentException("Solo puedes pagar reservas delivery pendientes.");
            }
        }

        if (reserva.fechaExpiracion() != null && LocalDateTime.now().isAfter(reserva.fechaExpiracion())) {
            for (ReservaInfo item : reservasGrupo) {
                jdbcTemplate.update("UPDATE reserva SET estado = ? WHERE id_reserva = ?", "VENCIDA", item.idReserva());
                jdbcTemplate.update("UPDATE ejemplar SET estado = ? WHERE id_ejemplar = ?", "DISPONIBLE", item.idEjemplar());
            }
            throw new IllegalArgumentException("La reserva esta vencida. El ejemplar vuelve a estar disponible.");
        }

        Integer idEmpleado = findEmpleadoForLoan();
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            var ps = connection.prepareStatement(
                    "INSERT INTO prestamo (id_usuario, id_empleado, fecha_prestamo, fecha_limite, tipo_prestamo, estado) " +
                    "VALUES (?, ?, ?, ?, ?, ?)",
                    Statement.RETURN_GENERATED_KEYS
            );
            ps.setInt(1, reserva.idUsuario());
            ps.setInt(2, idEmpleado);
            ps.setDate(3, Date.valueOf(reserva.fechaPrestamo()));
            ps.setDate(4, Date.valueOf(reserva.fechaLimite()));
            ps.setString(5, reserva.tipoPrestamo());
            ps.setString(6, "PENDIENTE_ENTREGA");
            return ps;
        }, keyHolder);
        Integer idPrestamo = keyHolder.getKey().intValue();

        List<String> codigosEntrega = new ArrayList<>();
        for (ReservaInfo item : reservasGrupo) {
            String codigoItem = generateDeliveryCode();
            codigosEntrega.add(codigoItem);
            jdbcTemplate.update(
                    "INSERT INTO detalle_prestamo (id_prestamo, id_ejemplar, codigo_entrega, estado_entrega) VALUES (?, ?, ?, ?)",
                    idPrestamo, item.idEjemplar(), codigoItem, "PENDIENTE_ENTREGA"
            );
        }
        insertLoanAudit(idPrestamo, "PRESTAMO_CREADO", null, "PENDIENTE_ENTREGA",
                "Prestamo creado desde reserva delivery pagada y pendiente de entrega.");

        String codigoEntrega = codigosEntrega.isEmpty() ? generateDeliveryCode() : codigosEntrega.get(0);
        Integer idDelivery = crearDelivery(reserva.idUsuario(), idPrestamo,
                buildDeliveryRequest(reserva), "PENDIENTE_ENTREGA", codigoEntrega);

        for (int i = 0; i < reservasGrupo.size(); i++) {
            ReservaInfo item = reservasGrupo.get(i);
            String codigoItem = i < codigosEntrega.size() ? codigosEntrega.get(i) : generateDeliveryCode();
            jdbcTemplate.update("UPDATE reserva SET estado = ?, fecha_expiracion = ?, codigo_entrega = ? WHERE id_reserva = ?",
                    "PAGADA", Timestamp.valueOf(LocalDateTime.now().plusDays(7)), codigoItem, item.idReserva());
        }

        notificacionService.registrar(
                reserva.idUsuario(),
                "Pago de tu delivery recibido para \"" + buildTituloReservas(reservasGrupo) + "\". El bibliotecario confirmara la orden.",
                "PAGO",
                "Pago recibido - Biblioteca Nacional del Peru"
        );

        request.setTipo("RESERVA_DELIVERY");
        request.setIdReferencia(idReserva);
        pagoService.procesarPago(usuario.getIdUsuario(), "RESERVA_DELIVERY", idReserva,
                calcularMontoDelivery(reservasGrupo.size()), request);
        for (int i = 0; i < reservasGrupo.size(); i++) {
            ReservaInfo item = reservasGrupo.get(i);
            String codigoItem = i < codigosEntrega.size() ? codigosEntrega.get(i) : codigoEntrega;
            enviarCodigoEntrega(usuario, item.titulo(), codigoItem);
        }
    }

    private BigDecimal calcularMontoDelivery(int cantidadLibros) {
        int cantidad = Math.max(cantidadLibros, 1);
        return new BigDecimal("10.00").add(new BigDecimal("5.00").multiply(BigDecimal.valueOf(cantidad - 1)));
    }

    private String generateDeliveryCode() {
        return String.format("%06d", ThreadLocalRandom.current().nextInt(1_000_000));
    }

    private void enviarCodigoEntrega(Usuario usuario, String titulo, String codigoEntrega) {
        if (usuario == null || isBlank(usuario.getEmail())) {
            return;
        }
        try {
            emailService.sendDeliveryCode(usuario.getEmail(), usuario.getFirstname(), titulo, codigoEntrega);
        } catch (Exception ex) {
            log.warn("No se pudo enviar el codigo de entrega por correo al usuario {}: {}", usuario.getIdUsuario(), ex.getMessage());
        }
    }

    @Transactional
    public int enviarRecordatorios() {
        return enviarRecordatorios(null, false);
    }

    @Scheduled(cron = "0 0 8 * * *", zone = "America/Lima")
    public void enviarRecordatoriosAutomaticosTresDias() {
        int enviados = enviarRecordatorios(3, true);
        if (enviados > 0) {
            log.info("Recordatorios automaticos de devolucion enviados: {}", enviados);
        }
    }

    private int enviarRecordatorios(Integer diasRestantesObjetivo, boolean evitarDuplicadosDelDia) {
        String sql = """
            SELECT p.id_prestamo, p.id_usuario, p.fecha_limite, l.titulo
            FROM prestamo p
            JOIN detalle_prestamo dp ON dp.id_prestamo = p.id_prestamo
            JOIN ejemplar e ON e.id_ejemplar = dp.id_ejemplar
            JOIN libro l ON l.id_libro = e.id_libro
            WHERE p.estado = 'ENTREGADO'
              AND p.fecha_limite IS NOT NULL
        """;
        List<Object[]> rows = jdbcTemplate.query(sql, (rs, rowNum) -> new Object[]{
                rs.getInt("id_prestamo"),
                rs.getInt("id_usuario"),
                rs.getDate("fecha_limite"),
                rs.getString("titulo")
        });

        int enviados = 0;
        for (Object[] row : rows) {
            Integer idPrestamo = (Integer) row[0];
            Integer idUsuario = (Integer) row[1];
            java.sql.Date fechaLimiteSql = (java.sql.Date) row[2];
            String titulo = (String) row[3];
            LocalDate fechaLimite = fechaLimiteSql.toLocalDate();
            int diasRestantes = (int) ChronoUnit.DAYS.between(LocalDate.now(), fechaLimite);

            if (diasRestantesObjetivo != null && diasRestantes != diasRestantesObjetivo) {
                continue;
            }

            if (evitarDuplicadosDelDia && reminderAlreadySentToday(idPrestamo)) {
                continue;
            }

            Usuario usuario = usuarioRepository.findById(idUsuario).orElse(null);
            if (usuario != null && usuario.getEmail() != null && !usuario.getEmail().isBlank()) {
                try {
                    emailService.sendReturnReminder(
                            usuario.getEmail(),
                            usuario.getFirstname(),
                            titulo,
                            fechaLimite.toString(),
                            diasRestantes
                    );
                    if (evitarDuplicadosDelDia) {
                        insertLoanAudit(
                                idPrestamo,
                                "RECORDATORIO_DEVOLUCION_AUTO",
                                null,
                                "PENDIENTE_DEVOLUCION",
                                "Recordatorio automatico enviado faltando " + diasRestantes + " dias para la devolucion."
                        );
                    }
                    enviados++;
                } catch (Exception ex) {
                    log.error("Error al enviar recordatorio al usuario {}: {}", idUsuario, ex.getMessage());
                }
            }
        }
        return enviados;
    }

    private boolean reminderAlreadySentToday(Integer idPrestamo) {
        Integer total = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM prestamo_audit WHERE id_prestamo = ? AND accion = ? AND DATE(fecha) = CURRENT_DATE",
                Integer.class,
                idPrestamo,
                "RECORDATORIO_DEVOLUCION_AUTO"
        );
        return total != null && total > 0;
    }

    private void insertLoanAudit(Integer idPrestamo, String accion, String estadoAnterior, String estadoNuevo, String detalle) {
        jdbcTemplate.update(
                "INSERT INTO prestamo_audit (id_prestamo, accion, estado_anterior, estado_nuevo, detalle, fecha) VALUES (?, ?, ?, ?, ?, NOW())",
                idPrestamo,
                accion,
                estadoAnterior,
                estadoNuevo,
                detalle
        );
    }

    private String multasSql() {
        return "SELECT m.id_multa, p.id_prestamo, u.id_usuario, " +
                "CONCAT(COALESCE(u.nombre, ''), ' ', COALESCE(u.apellido, '')) AS usuario, " +
                "u.numero_documento, l.titulo, e.codigo_barras, dv.fecha_devolucion, m.monto, m.motivo, m.estado " +
                "FROM multa m " +
                "JOIN devolucion dv ON dv.id_devolucion = m.id_devolucion " +
                "JOIN prestamo p ON p.id_prestamo = dv.id_prestamo " +
                "JOIN usuario u ON u.id_usuario = p.id_usuario " +
                "JOIN detalle_prestamo dp ON dp.id_prestamo = p.id_prestamo AND (dv.id_ejemplar = dp.id_ejemplar OR dv.id_ejemplar IS NULL) " +
                "JOIN ejemplar e ON e.id_ejemplar = dp.id_ejemplar " +
                "JOIN libro l ON l.id_libro = e.id_libro ";
    }

    private MultaResponse findMultaForUser(Integer idMulta, Integer idUsuario) {
        MultaResponse multa = jdbcTemplate.query(
                multasSql() + " WHERE m.id_multa = ? AND p.id_usuario = ?",
                rs -> rs.next() ? mapMulta(rs, 0) : null,
                idMulta,
                idUsuario
        );

        if (multa != null) {
            return multa;
        }

        throw new IllegalArgumentException("No se encontro la multa.");
    }

    private MultaResponse mapMulta(java.sql.ResultSet rs, int rowNum) throws java.sql.SQLException {
        return new MultaResponse(
                rs.getInt("id_multa"),
                rs.getInt("id_prestamo"),
                rs.getInt("id_usuario"),
                rs.getString("usuario") == null ? "" : rs.getString("usuario").trim(),
                rs.getString("numero_documento"),
                rs.getString("titulo"),
                rs.getString("codigo_barras"),
                rs.getDate("fecha_devolucion") == null ? null : rs.getDate("fecha_devolucion").toLocalDate(),
                rs.getBigDecimal("monto"),
                rs.getString("motivo"),
                rs.getString("estado")
        );
    }

    private void enviarCorreoPagoMulta(Usuario usuario, MultaResponse multa, PagoRequest request) {
        if (usuario.getEmail() == null || usuario.getEmail().isBlank()) {
            return;
        }

        String metodoPago = request != null && "MERCADO_PAGO".equalsIgnoreCase(request.getMetodoPago())
                ? "Mercado Pago"
                : "Tarjeta";

        try {
            emailService.sendFinePaymentConfirmation(
                    usuario.getEmail(),
                    usuario.getFirstname(),
                    multa.getTitulo(),
                    "S/ " + multa.getMonto().toPlainString(),
                    metodoPago
            );
        } catch (Exception ex) {
            log.warn("No se pudo enviar confirmacion de pago de multa {} al usuario {}: {}",
                    multa.getIdMulta(), usuario.getIdUsuario(), ex.getMessage());
        }
    }

    private PagoObjetivo resolverPagoObjetivo(String rawTipo, Integer idReferencia, Usuario usuario) {
        String tipo = rawTipo.trim().toUpperCase();

        if ("MULTA".equals(tipo)) {
            MultaResponse multa = findMultaForUser(idReferencia, usuario.getIdUsuario());
            if ("PAGADA".equalsIgnoreCase(multa.getEstado())) {
                throw new IllegalArgumentException("La multa ya fue pagada.");
            }
            return new PagoObjetivo("MULTA", idReferencia, multa.getMonto(), "Multa Biblioteca BNP");
        }

        if ("DELIVERY".equals(tipo)) {
            Integer count = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM delivery d " +
                    "JOIN prestamo p ON p.id_prestamo = d.id_prestamo " +
                    "WHERE d.id_delivery = ? AND p.id_usuario = ? AND UPPER(COALESCE(d.estado, 'PENDIENTE_PAGO')) = 'PENDIENTE_PAGO'",
                    Integer.class,
                    idReferencia,
                    usuario.getIdUsuario()
            );
            if (count == null || count == 0) {
                throw new IllegalArgumentException("No se encontro un delivery pendiente para pagar.");
            }
            return new PagoObjetivo("DELIVERY", idReferencia, new BigDecimal("10.00"), "Delivery Biblioteca BNP");
        }

        if ("RESERVA_DELIVERY".equals(tipo)) {
            ReservaInfo reserva = findReservaActiva(idReferencia);
            if (!reserva.idUsuario().equals(usuario.getIdUsuario())) {
                throw new IllegalArgumentException("No se encontro una reserva delivery pendiente para pagar.");
            }
            if (!"PENDIENTE".equalsIgnoreCase(reserva.estado()) || !"DELIVERY".equalsIgnoreCase(reserva.tipoPrestamo())) {
                throw new IllegalArgumentException("Solo puedes pagar reservas delivery pendientes.");
            }
            if (reserva.fechaExpiracion() != null && LocalDateTime.now().isAfter(reserva.fechaExpiracion())) {
                throw new IllegalArgumentException("La reserva esta vencida. Vuelve a reservar el libro.");
            }
            List<ReservaInfo> reservasGrupo = findReservasDelGrupo(reserva);
            return new PagoObjetivo(
                    "RESERVA_DELIVERY",
                    idReferencia,
                    calcularMontoDelivery(reservasGrupo.size()),
                    "Reserva delivery Biblioteca BNP"
            );
        }

        throw new IllegalArgumentException("Tipo de pago no soportado.");
    }

    private PagoReferencia parseMercadoPagoReference(String externalReference) {
        String[] parts = externalReference.split("-");
        if (parts.length < 5 || !"BNP".equals(parts[0])) {
            throw new IllegalArgumentException("Referencia de Mercado Pago invalida.");
        }

        try {
            return new PagoReferencia(
                    parts[1],
                    Integer.parseInt(parts[2]),
                    Integer.parseInt(parts[3])
            );
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Referencia de Mercado Pago invalida.");
        }
    }

    private record LibroInfo(Integer idLibro, String titulo) {
    }

    private record EjemplarInfo(Integer idEjemplar, String codigoBarras) {
    }

    private record PrestamoInfo(Integer idPrestamo, String tipoPrestamo) {
    }

    private record DeliveryPaymentInfo(Integer idPrestamo, String titulo) {
    }

    private record PrestamoEntregaInfo(Integer idPrestamo, Integer idUsuario, String estado, String titulo) {
    }

    private record DevolucionPrestamoInfo(Integer idPrestamo, Integer idUsuario, LocalDate fechaLimite, String estado, String titulo, String codigoBarras, Integer idEjemplar, BigDecimal precioLibro) {
    }

    private record PagoObjetivo(String tipo, Integer idReferencia, BigDecimal monto, String titulo) {
    }

    private record PagoReferencia(String tipo, Integer idReferencia, Integer idUsuario) {
    }

    private record ReservaInfo(
            Integer idReserva,
            Integer idUsuario,
            Integer idEjemplar,
            LocalDateTime fechaExpiracion,
            LocalDate fechaPrestamo,
            LocalDate fechaLimite,
            String tipoPrestamo,
            String estado,
            String titulo,
            String grupoReserva,
            String deliveryDireccion,
            String deliveryReferencia,
            String deliveryDistrito,
            String deliveryCiudad,
            LocalDate deliveryFechaEntrega,
            String deliveryTurno,
            String deliveryObservaciones
    ) {
    }
}
