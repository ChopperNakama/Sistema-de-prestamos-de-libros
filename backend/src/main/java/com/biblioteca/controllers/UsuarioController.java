package com.biblioteca.controllers;
import com.biblioteca.services.*;
import com.biblioteca.models.*;

import java.security.Principal;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(value = "/api/v1/usuario")
public class UsuarioController {
    private final UsuarioService usuarioService;

    public UsuarioController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }
    
    @GetMapping(value = "{id}")
    public ResponseEntity<UsuarioDTO> getUsuario(@PathVariable String id)
    {
        UsuarioDTO usuarioDTO = usuarioService.getUsuario(id);
        if (usuarioDTO==null)
        {
           return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(usuarioDTO);
    }

    @GetMapping(value = "me")
    public ResponseEntity<UsuarioDTO> getMiCuenta(Principal principal)
    {
        UsuarioDTO usuarioDTO = usuarioService.getUsuario(principal.getName());
        if (usuarioDTO==null)
        {
           return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(usuarioDTO);
    }

    @GetMapping(value = "me/notificaciones")
    public ResponseEntity<List<NotificacionResponse>> listarMisNotificaciones(Principal principal)
    {
        return ResponseEntity.ok(usuarioService.listarMisNotificaciones(principal.getName()));
    }

    @PutMapping()
    public ResponseEntity<UsuarioResponse> actualizarUsuario(@RequestBody UsuarioRequest usuarioRequest)
    {
        return ResponseEntity.ok(usuarioService.actualizarUsuario(usuarioRequest));
    }

    @PutMapping(value = "me")
    public ResponseEntity<UsuarioDTO> actualizarMiCuenta(@RequestBody UsuarioRequest usuarioRequest, Principal principal)
    {
        return ResponseEntity.ok(usuarioService.actualizarMiCuenta(principal.getName(), usuarioRequest));
    }

    @PutMapping(value = "me/password")
    public ResponseEntity<UsuarioResponse> cambiarContrasena(@RequestBody PasswordChangeRequest request, Principal principal)
    {
        return ResponseEntity.ok(usuarioService.cambiarContrasena(principal.getName(), request));
    }
}

