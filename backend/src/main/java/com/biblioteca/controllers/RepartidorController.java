package com.biblioteca.controllers;

import com.biblioteca.models.DeliveryConfirmRequest;
import com.biblioteca.models.RepartidorDeliveryDTO;
import com.biblioteca.models.RepartidorEstadoDTO;
import com.biblioteca.services.RepartidorService;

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
@RequestMapping("/api/v1/repartidor")
public class RepartidorController {

    private final RepartidorService repartidorService;

    public RepartidorController(RepartidorService repartidorService) {
        this.repartidorService = repartidorService;
    }

    @GetMapping("/deliveries")
    public ResponseEntity<List<RepartidorDeliveryDTO>> listarDeliveriesAprobados(Principal principal) {
        return ResponseEntity.ok(repartidorService.listarDeliveriesAprobados(principal.getName()));
    }

    @GetMapping("/deliveries/historial")
    public ResponseEntity<List<RepartidorDeliveryDTO>> listarHistorialDeliveries(Principal principal) {
        return ResponseEntity.ok(repartidorService.listarHistorialDeliveries(principal.getName()));
    }

    @PutMapping("/deliveries/{idDelivery}/confirmar")
    public ResponseEntity<Void> confirmarEntrega(
            @PathVariable Integer idDelivery,
            @RequestBody DeliveryConfirmRequest request,
            Principal principal
    ) {
        repartidorService.confirmarEntrega(idDelivery, request == null ? null : request.getCodigoEntrega(), principal.getName());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/estado")
    public ResponseEntity<RepartidorEstadoDTO> obtenerEstado(Principal principal) {
        return ResponseEntity.ok(repartidorService.obtenerEstado(principal.getName()));
    }

    @PutMapping("/estado/en-ruta")
    public ResponseEntity<RepartidorEstadoDTO> marcarEnRuta(Principal principal) {
        return ResponseEntity.ok(repartidorService.marcarEnRuta(principal.getName()));
    }

    @PutMapping("/estado/en-base")
    public ResponseEntity<RepartidorEstadoDTO> marcarEnBase(Principal principal) {
        return ResponseEntity.ok(repartidorService.marcarEnBase(principal.getName()));
    }
}
