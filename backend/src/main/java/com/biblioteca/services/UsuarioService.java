package com.biblioteca.services;

import com.biblioteca.models.PasswordChangeRequest;
import com.biblioteca.models.NotificacionResponse;
import com.biblioteca.models.Usuario;
import com.biblioteca.models.UsuarioDTO;
import com.biblioteca.models.UsuarioRequest;
import com.biblioteca.models.UsuarioResponse;
import com.biblioteca.repositories.UsuarioRepository;

import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import jakarta.transaction.Transactional;
import static com.biblioteca.services.StringUtils.isBlank;
import static com.biblioteca.services.StringUtils.clean;

@Service
public class UsuarioService {
    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final JdbcTemplate jdbcTemplate;

    public UsuarioService(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder, JdbcTemplate jdbcTemplate) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Transactional
    public UsuarioResponse actualizarUsuario(UsuarioRequest usuarioRequest) {
        usuarioRepository.actualizarUsuario(
            usuarioRequest.getNumeroDocumento(),
            usuarioRequest.getFirstname(),
            usuarioRequest.getLastname(),
            usuarioRequest.getEmail(),
            usuarioRequest.getPhone()
        );

        return new UsuarioResponse("Datos de cuenta actualizados correctamente.");
    }

    @Transactional
    public UsuarioDTO actualizarMiCuenta(String numeroDocumento, UsuarioRequest usuarioRequest) {
        Usuario usuario = findByNumeroDocumento(numeroDocumento);
        validateAccountRequest(usuarioRequest, usuario);

        usuario.setFirstname(clean(usuarioRequest.getFirstname()));
        usuario.setLastname(clean(usuarioRequest.getLastname()));
        usuario.setEmail(clean(usuarioRequest.getEmail()));
        usuario.setPhone(clean(usuarioRequest.getPhone()));
        usuarioRepository.save(usuario);

        return toDto(usuario);
    }

    @Transactional
    public UsuarioResponse cambiarContrasena(String numeroDocumento, PasswordChangeRequest request) {
        Usuario usuario = findByNumeroDocumento(numeroDocumento);

        if (request == null || isBlank(request.getCurrentPassword()) || isBlank(request.getNewPassword())) {
            throw new IllegalArgumentException("Completa la contrasena actual y la nueva contrasena.");
        }

        if (!passwordEncoder.matches(request.getCurrentPassword(), usuario.getPassword())) {
            throw new IllegalArgumentException("La contrasena actual no es correcta.");
        }

        if (request.getNewPassword().trim().length() < 8) {
            throw new IllegalArgumentException("La nueva contrasena debe tener minimo 8 caracteres.");
        }

        usuario.setPassword(passwordEncoder.encode(request.getNewPassword().trim()));
        usuarioRepository.save(usuario);
        return new UsuarioResponse("Contrasena actualizada correctamente.");
    }

    public UsuarioDTO getUsuario(String numeroDocumento) {
        Usuario usuario = usuarioRepository.findByNumeroDocumento(numeroDocumento).orElse(null);

        if (usuario != null) {
            return toDto(usuario);
        }

        return null;
    }

    public List<NotificacionResponse> listarMisNotificaciones(String numeroDocumento) {
        Usuario usuario = findByNumeroDocumento(numeroDocumento);
        return jdbcTemplate.query(
                "SELECT id_notificacion, mensaje, fecha, tipo, estado " +
                "FROM notificacion WHERE id_usuario = ? ORDER BY fecha DESC, id_notificacion DESC LIMIT 10",
                (rs, rowNum) -> new NotificacionResponse(
                        rs.getInt("id_notificacion"),
                        rs.getString("mensaje"),
                        rs.getTimestamp("fecha") == null ? null : rs.getTimestamp("fecha").toLocalDateTime(),
                        rs.getString("tipo"),
                        rs.getString("estado")
                ),
                usuario.getIdUsuario()
        );
    }

    private Usuario findByNumeroDocumento(String numeroDocumento) {
        return usuarioRepository.findByNumeroDocumento(numeroDocumento)
                .orElseThrow(() -> new IllegalArgumentException("No existe el usuario autenticado."));
    }

    private void validateAccountRequest(UsuarioRequest request, Usuario usuario) {
        if (request == null || isBlank(request.getFirstname()) || isBlank(request.getLastname())) {
            throw new IllegalArgumentException("Completa nombres y apellidos.");
        }

        if (!isBlank(request.getEmail())) {
            usuarioRepository.findByEmail(request.getEmail().trim())
                    .filter(owner -> !owner.getIdUsuario().equals(usuario.getIdUsuario()))
                    .ifPresent(owner -> {
                        throw new IllegalArgumentException("Ya existe otra cuenta con ese correo.");
                    });
        }
    }

    private UsuarioDTO toDto(Usuario usuario) {
        String fechaRegistro = usuario.getFechaRegistro() == null ? null : usuario.getFechaRegistro().toString();
        return new UsuarioDTO(
            usuario.getUsername(),
            usuario.getFirstname(),
            usuario.getLastname(),
            usuario.getDocumentType(),
            usuario.getEmail(),
            usuario.getPhone(),
            fechaRegistro
        );
    }

}
