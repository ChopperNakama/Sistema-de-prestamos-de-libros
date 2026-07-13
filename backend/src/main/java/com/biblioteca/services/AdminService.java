package com.biblioteca.services;
import com.biblioteca.security.*;
import com.biblioteca.repositories.*;
import com.biblioteca.models.*;

import java.math.BigDecimal;
import java.sql.Date;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.biblioteca.repositories.LibroRepository;
import com.biblioteca.models.Role;
import com.biblioteca.models.Usuario;
import com.biblioteca.repositories.UsuarioRepository;
import static com.biblioteca.services.StringUtils.isBlank;
import static com.biblioteca.services.StringUtils.trimToNull;

@Service
public class AdminService {
    private final UsuarioRepository userRepository;
    private final LibroRepository libroRepository;
    private final PasswordEncoder passwordEncoder;
    private final JdbcTemplate jdbcTemplate;

    public AdminService(UsuarioRepository userRepository, LibroRepository libroRepository, PasswordEncoder passwordEncoder, JdbcTemplate jdbcTemplate) {
        this.userRepository = userRepository;
        this.libroRepository = libroRepository;
        this.passwordEncoder = passwordEncoder;
        this.jdbcTemplate = jdbcTemplate;
    }

    public AdminStatsDTO getStats() {
        return new AdminStatsDTO(
                userRepository.countByRole(Role.USER),
                userRepository.countByRole(Role.EMPLEADO),
                userRepository.countByRole(Role.REPARTIDOR),
                userRepository.countByRole(Role.ADMIN),
                libroRepository.count(),
                countLibrosDisponibles()
        );
    }

    public AdminAnalyticsDTO getAnalytics(LocalDate inicio, LocalDate fin) {
        LocalDate fechaFin = fin == null ? LocalDate.now() : fin;
        LocalDate fechaInicio = inicio == null ? fechaFin.minusWeeks(8) : inicio;
        if (fechaInicio.isAfter(fechaFin)) {
            throw new IllegalArgumentException("La fecha de inicio no puede ser mayor que la fecha fin.");
        }

        Date desde = Date.valueOf(fechaInicio);
        Date hasta = Date.valueOf(fechaFin);

        return new AdminAnalyticsDTO(
                countPrestamosByRange(desde, hasta),
                countDevolucionesByRange(desde, hasta),
                countMultasByRange(desde, hasta),
                sumMultasByEstadoAndRange("PENDIENTE", desde, hasta),
                sumMultasByEstadoAndRange("PAGADA", desde, hasta),
                getRangeAnalytics(desde, hasta)
        );
    }

    private int countTable(String table) {
        Integer count = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM " + table, Integer.class);
        return count == null ? 0 : count;
    }

    private BigDecimal sumMultasByEstado(String estado) {
        BigDecimal total = jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(monto), 0) FROM multa WHERE UPPER(COALESCE(estado, 'PENDIENTE')) = ?",
                BigDecimal.class,
                estado
        );
        return total == null ? BigDecimal.ZERO : total;
    }

    private int countPrestamosByRange(Date inicio, Date fin) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM prestamo WHERE DATE(fecha_prestamo) BETWEEN ? AND ?",
                Integer.class,
                inicio,
                fin
        );
        return count == null ? 0 : count;
    }

    private int countDevolucionesByRange(Date inicio, Date fin) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM devolucion WHERE DATE(fecha_devolucion) BETWEEN ? AND ?",
                Integer.class,
                inicio,
                fin
        );
        return count == null ? 0 : count;
    }

    private int countMultasByRange(Date inicio, Date fin) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM multa m JOIN devolucion dv ON dv.id_devolucion = m.id_devolucion " +
                        "WHERE DATE(dv.fecha_devolucion) BETWEEN ? AND ?",
                Integer.class,
                inicio,
                fin
        );
        return count == null ? 0 : count;
    }

    private BigDecimal sumMultasByEstadoAndRange(String estado, Date inicio, Date fin) {
        BigDecimal total = jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(m.monto), 0) FROM multa m " +
                        "JOIN devolucion dv ON dv.id_devolucion = m.id_devolucion " +
                        "WHERE UPPER(COALESCE(m.estado, 'PENDIENTE')) = ? " +
                        "AND DATE(dv.fecha_devolucion) BETWEEN ? AND ?",
                BigDecimal.class,
                estado,
                inicio,
                fin
        );
        return total == null ? BigDecimal.ZERO : total;
    }

    private List<AdminMonthlyAnalyticsDTO> getRangeAnalytics(Date inicio, Date fin) {
        return List.of(new AdminMonthlyAnalyticsDTO(
                "Rango seleccionado",
                countPrestamosByRange(inicio, fin),
                countDevolucionesByRange(inicio, fin),
                countMultasByRange(inicio, fin)
        ));
    }

    private long countLibrosDisponibles() {
        Long count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM libro l WHERE EXISTS (" +
                "SELECT 1 FROM ejemplar e WHERE e.id_libro = l.id_libro " +
                "AND UPPER(COALESCE(e.estado, 'DISPONIBLE')) = 'DISPONIBLE'" +
                ")",
                Long.class
        );
        return count == null ? 0 : count;
    }

    public List<EmpleadoDTO> listarEmpleados() {
        return userRepository.findAll()
                .stream()
                .filter(user -> user.getRole() == Role.EMPLEADO)
                .map(this::toEmpleadoDTO)
                .toList();
    }

    public EmpleadoDTO crearEmpleado(EmpleadoRequest request) {
        validarEmpleado(request, true);

        if (userRepository.findByNumeroDocumento(request.getNumeroDocumento()).isPresent()) {
            throw new IllegalArgumentException("Ya existe un usuario con ese numero de documento.");
        }

        Optional<Usuario> emailOwner = userRepository.findByEmail(request.getEmail());
        if (emailOwner.isPresent()) {
            throw new IllegalArgumentException("Ya existe un usuario con ese correo.");
        }

        Usuario user = new Usuario();
        copiarCamposEmpleado(request, user);
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setRole(Role.EMPLEADO);
        userRepository.save(user);
        upsertEmployeeCargo(user.getIdUsuario(), request.getCargo());

        return toEmpleadoDTO(user);
    }

    public EmpleadoDTO actualizarEmpleado(String numeroDocumento, EmpleadoRequest request) {
        validarEmpleado(request, false);
        Usuario user = userRepository.findByNumeroDocumento(numeroDocumento)
                .orElseThrow(() -> new IllegalArgumentException("No existe el empleado seleccionado."));

        if (user.getRole() != Role.EMPLEADO) {
            throw new IllegalArgumentException("El usuario seleccionado no es empleado.");
        }

        Optional<Usuario> emailOwner = userRepository.findByEmail(request.getEmail());
        if (emailOwner.isPresent() && !emailOwner.get().getUsername().equals(numeroDocumento)) {
            throw new IllegalArgumentException("Ya existe otro usuario con ese correo.");
        }

        copiarCamposEmpleado(request, user);
        if (!isBlank(request.getPassword())) {
            user.setPassword(passwordEncoder.encode(request.getPassword()));
        }
        user.setRole(Role.EMPLEADO);
        userRepository.save(user);
        upsertEmployeeCargo(user.getIdUsuario(), request.getCargo());

        return toEmpleadoDTO(user);
    }

    public void eliminarEmpleado(String numeroDocumento) {
        Usuario user = userRepository.findByNumeroDocumento(numeroDocumento)
                .orElseThrow(() -> new IllegalArgumentException("No existe el empleado seleccionado."));

        if (user.getRole() != Role.EMPLEADO) {
            throw new IllegalArgumentException("Solo puedes eliminar usuarios con rol EMPLEADO desde este modulo.");
        }

        jdbcTemplate.update("DELETE FROM empleado WHERE id_usuario = ?", user.getIdUsuario());
        userRepository.delete(user);
    }

    public List<RepartidorDTO> listarRepartidores() {
        return userRepository.findAll()
                .stream()
                .filter(user -> user.getRole() == Role.REPARTIDOR)
                .map(this::toRepartidorDTO)
                .toList();
    }

    public RepartidorDTO crearRepartidor(RepartidorRequest request) {
        validarRepartidor(request, true);

        if (userRepository.findByNumeroDocumento(request.getNumeroDocumento()).isPresent()) {
            throw new IllegalArgumentException("Ya existe un usuario con ese numero de documento.");
        }

        Optional<Usuario> emailOwner = userRepository.findByEmail(request.getEmail());
        if (emailOwner.isPresent()) {
            throw new IllegalArgumentException("Ya existe un usuario con ese correo.");
        }

        Usuario user = new Usuario();
        copiarCamposRepartidor(request, user);
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setRole(Role.REPARTIDOR);
        userRepository.save(user);
        upsertRepartidor(user);

        return toRepartidorDTO(user);
    }

    public RepartidorDTO actualizarRepartidor(String numeroDocumento, RepartidorRequest request) {
        validarRepartidor(request, false);
        Usuario user = userRepository.findByNumeroDocumento(numeroDocumento)
                .orElseThrow(() -> new IllegalArgumentException("No existe el repartidor seleccionado."));

        if (user.getRole() != Role.REPARTIDOR) {
            throw new IllegalArgumentException("El usuario seleccionado no es repartidor.");
        }

        Optional<Usuario> emailOwner = userRepository.findByEmail(request.getEmail());
        if (emailOwner.isPresent() && !emailOwner.get().getUsername().equals(numeroDocumento)) {
            throw new IllegalArgumentException("Ya existe otro usuario con ese correo.");
        }

        copiarCamposRepartidor(request, user);
        if (!isBlank(request.getPassword())) {
            user.setPassword(passwordEncoder.encode(request.getPassword()));
        }
        user.setRole(Role.REPARTIDOR);
        userRepository.save(user);
        upsertRepartidor(user);

        return toRepartidorDTO(user);
    }

    public void eliminarRepartidor(String numeroDocumento) {
        Usuario user = userRepository.findByNumeroDocumento(numeroDocumento)
                .orElseThrow(() -> new IllegalArgumentException("No existe el repartidor seleccionado."));

        if (user.getRole() != Role.REPARTIDOR) {
            throw new IllegalArgumentException("Solo puedes eliminar usuarios con rol REPARTIDOR desde este modulo.");
        }

        jdbcTemplate.update("UPDATE delivery SET id_repartidor = NULL WHERE id_repartidor IN (SELECT id_repartidor FROM repartidor WHERE id_usuario = ?)", user.getIdUsuario());
        jdbcTemplate.update("DELETE FROM repartidor WHERE id_usuario = ?", user.getIdUsuario());
        userRepository.delete(user);
    }

    private void copiarCamposEmpleado(EmpleadoRequest request, Usuario user) {
        user.setNumeroDocumento(request.getNumeroDocumento().trim());
        user.setFirstname(trimToNull(request.getFirstname()));
        user.setLastname(trimToNull(request.getLastname()));
        user.setDocumentType("dni");
        user.setEmail(request.getEmail().trim());
        user.setPhone(trimToNull(request.getPhone()));
        if (user.getFechaRegistro() == null) {
            user.setFechaRegistro(java.time.LocalDateTime.now());
        }
    }

    private void validarEmpleado(EmpleadoRequest request, boolean requirePassword) {
        if (request == null || isBlank(request.getNumeroDocumento()) || isBlank(request.getFirstname())
                || isBlank(request.getLastname()) || isBlank(request.getEmail())) {
            throw new IllegalArgumentException("Completa los campos obligatorios del empleado.");
        }

        request.setDocumentType("dni");
        if (!request.getNumeroDocumento().matches("^[0-9]{8}$")) {
            throw new IllegalArgumentException("El DNI debe tener exactamente 8 digitos.");
        }

        if (requirePassword && isBlank(request.getPassword())) {
            throw new IllegalArgumentException("La contrasena temporal del empleado es obligatoria.");
        }

        if (!isBlank(request.getPassword()) && request.getPassword().length() < 8) {
            throw new IllegalArgumentException("La contrasena debe tener al menos 8 caracteres.");
        }
    }

    private void copiarCamposRepartidor(RepartidorRequest request, Usuario user) {
        user.setNumeroDocumento(request.getNumeroDocumento().trim());
        user.setFirstname(trimToNull(request.getFirstname()));
        user.setLastname(trimToNull(request.getLastname()));
        user.setDocumentType("dni");
        user.setEmail(request.getEmail().trim());
        user.setPhone(trimToNull(request.getPhone()));
        if (user.getFechaRegistro() == null) {
            user.setFechaRegistro(java.time.LocalDateTime.now());
        }
    }

    private void validarRepartidor(RepartidorRequest request, boolean requirePassword) {
        if (request == null || isBlank(request.getNumeroDocumento()) || isBlank(request.getFirstname())
                || isBlank(request.getLastname()) || isBlank(request.getEmail())) {
            throw new IllegalArgumentException("Completa los campos obligatorios del repartidor.");
        }

        request.setDocumentType("dni");
        if (!request.getNumeroDocumento().matches("^[0-9]{8}$")) {
            throw new IllegalArgumentException("El DNI debe tener exactamente 8 digitos.");
        }

        if (requirePassword && isBlank(request.getPassword())) {
            throw new IllegalArgumentException("La contrasena temporal del repartidor es obligatoria.");
        }

        if (!isBlank(request.getPassword()) && request.getPassword().length() < 8) {
            throw new IllegalArgumentException("La contrasena debe tener al menos 8 caracteres.");
        }
    }

    private EmpleadoDTO toEmpleadoDTO(Usuario user) {
        return new EmpleadoDTO(
                user.getUsername(),
                user.getFirstname(),
                user.getLastname(),
                user.getDocumentType(),
                user.getEmail(),
                user.getPhone(),
                getCargo(user.getIdUsuario()),
                user.getFechaRegistro() == null ? "" : user.getFechaRegistro().format(DateTimeFormatter.ISO_LOCAL_DATE)
        );
    }

    private String getCargo(Integer idUsuario) {
        List<String> cargos = jdbcTemplate.query(
                "SELECT cargo FROM empleado WHERE id_usuario = ?",
                (rs, rowNum) -> rs.getString("cargo"),
                idUsuario
        );
        return cargos.isEmpty() ? "" : cargos.get(0);
    }

    private RepartidorDTO toRepartidorDTO(Usuario user) {
        return new RepartidorDTO(
                getIdRepartidor(user.getIdUsuario()),
                user.getUsername(),
                user.getFirstname(),
                user.getLastname(),
                user.getDocumentType(),
                user.getEmail(),
                user.getPhone(),
                user.getFechaRegistro() == null ? "" : user.getFechaRegistro().format(DateTimeFormatter.ISO_LOCAL_DATE)
        );
    }

    private Integer getIdRepartidor(Integer idUsuario) {
        List<Integer> ids = jdbcTemplate.query(
                "SELECT id_repartidor FROM repartidor WHERE id_usuario = ?",
                (rs, rowNum) -> rs.getInt("id_repartidor"),
                idUsuario
        );
        return ids.isEmpty() ? null : ids.get(0);
    }

    private void upsertEmployeeCargo(Integer idUsuario, String cargo) {
        int updated = jdbcTemplate.update("UPDATE empleado SET cargo = ? WHERE id_usuario = ?", trimToNull(cargo), idUsuario);
        if (updated == 0) {
            jdbcTemplate.update("INSERT INTO empleado (id_usuario, cargo) VALUES (?, ?)", idUsuario, trimToNull(cargo));
        }
    }

    private void upsertRepartidor(Usuario user) {
        String nombre = ((user.getFirstname() == null ? "" : user.getFirstname()) + " " +
                (user.getLastname() == null ? "" : user.getLastname())).trim();
        int updated = jdbcTemplate.update(
                "UPDATE repartidor SET nombre = ?, telefono = ? WHERE id_usuario = ?",
                nombre,
                trimToNull(user.getPhone()),
                user.getIdUsuario()
        );
        if (updated == 0) {
            jdbcTemplate.update(
                    "INSERT INTO repartidor (id_usuario, nombre, telefono) VALUES (?, ?, ?)",
                    user.getIdUsuario(),
                    nombre,
                    trimToNull(user.getPhone())
            );
        }
    }

}

