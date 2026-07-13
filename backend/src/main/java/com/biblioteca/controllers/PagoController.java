package com.biblioteca.controllers;

import com.biblioteca.models.MercadoPagoConfirmRequest;
import com.biblioteca.models.MercadoPagoPreferenceRequest;
import com.biblioteca.models.MercadoPagoPreferenceResponse;
import com.biblioteca.services.PrestamoService;

import java.security.Principal;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/pagos")
public class PagoController {

    private final PrestamoService prestamoService;

    public PagoController(PrestamoService prestamoService) {
        this.prestamoService = prestamoService;
    }

    @PostMapping("/mercado-pago/preferencia")
    public ResponseEntity<MercadoPagoPreferenceResponse> crearPreferenciaMercadoPago(
            @RequestBody MercadoPagoPreferenceRequest request,
            Principal principal
    ) {
        return ResponseEntity.ok(prestamoService.crearPreferenciaMercadoPago(request, principal.getName()));
    }

    @PostMapping("/mercado-pago/confirmar")
    public ResponseEntity<Void> confirmarMercadoPago(
            @RequestBody MercadoPagoConfirmRequest request,
            Principal principal
    ) {
        prestamoService.confirmarPagoMercadoPago(request, principal.getName());
        return ResponseEntity.ok().build();
    }
}
