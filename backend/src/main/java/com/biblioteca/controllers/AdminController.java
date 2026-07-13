package com.biblioteca.controllers;
import com.biblioteca.services.*;
import com.biblioteca.models.*;

import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin")
public class AdminController {
    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    @GetMapping("stats")
    public ResponseEntity<AdminStatsDTO> getStats() {
        return ResponseEntity.ok(adminService.getStats());
    }

    @GetMapping("analytics")
    public ResponseEntity<AdminAnalyticsDTO> getAnalytics(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate inicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fin
    ) {
        return ResponseEntity.ok(adminService.getAnalytics(inicio, fin));
    }

    @GetMapping("empleados")
    public ResponseEntity<List<EmpleadoDTO>> listarEmpleados() {
        return ResponseEntity.ok(adminService.listarEmpleados());
    }

    @PostMapping("empleados")
    public ResponseEntity<EmpleadoDTO> crearEmpleado(@RequestBody EmpleadoRequest request) {
        return ResponseEntity.ok(adminService.crearEmpleado(request));
    }

    @PutMapping("empleados/{numeroDocumento}")
    public ResponseEntity<EmpleadoDTO> actualizarEmpleado(@PathVariable String numeroDocumento, @RequestBody EmpleadoRequest request) {
        return ResponseEntity.ok(adminService.actualizarEmpleado(numeroDocumento, request));
    }

    @DeleteMapping("empleados/{numeroDocumento}")
    public ResponseEntity<Void> eliminarEmpleado(@PathVariable String numeroDocumento) {
        adminService.eliminarEmpleado(numeroDocumento);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("repartidores")
    public ResponseEntity<List<RepartidorDTO>> listarRepartidores() {
        return ResponseEntity.ok(adminService.listarRepartidores());
    }

    @PostMapping("repartidores")
    public ResponseEntity<RepartidorDTO> crearRepartidor(@RequestBody RepartidorRequest request) {
        return ResponseEntity.ok(adminService.crearRepartidor(request));
    }

    @PutMapping("repartidores/{numeroDocumento}")
    public ResponseEntity<RepartidorDTO> actualizarRepartidor(@PathVariable String numeroDocumento, @RequestBody RepartidorRequest request) {
        return ResponseEntity.ok(adminService.actualizarRepartidor(numeroDocumento, request));
    }

    @DeleteMapping("repartidores/{numeroDocumento}")
    public ResponseEntity<Void> eliminarRepartidor(@PathVariable String numeroDocumento) {
        adminService.eliminarRepartidor(numeroDocumento);
        return ResponseEntity.noContent().build();
    }
}

