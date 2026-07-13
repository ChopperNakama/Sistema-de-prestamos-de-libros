package com.biblioteca.controllers;

import com.biblioteca.models.DeliveryRequest;
import com.biblioteca.models.DeliveryResponse;
import com.biblioteca.models.DevolucionRequest;
import com.biblioteca.models.DevolucionResponse;
import com.biblioteca.models.MultaResponse;
import com.biblioteca.models.PagoRequest;
import com.biblioteca.models.PrestamoRequest;
import com.biblioteca.models.PrestamoResponse;
import com.biblioteca.models.PrestamoResumenResponse;
import com.biblioteca.models.UsuarioResumen;
import com.biblioteca.services.PrestamoService;

import java.security.Principal;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/prestamos")
public class PrestamoController {
    private final PrestamoService prestamoService;

    public PrestamoController(PrestamoService prestamoService) {
        this.prestamoService = prestamoService;
    }

    @PostMapping
    public ResponseEntity<PrestamoResponse> solicitar(@RequestBody PrestamoRequest request, Principal principal) {
        return ResponseEntity.ok(prestamoService.solicitar(principal.getName(), request));
    }

    @PostMapping("/{idPrestamo}/delivery")
    public ResponseEntity<DeliveryResponse> registrarDelivery(
            @PathVariable Integer idPrestamo,
            @RequestBody DeliveryRequest request,
            Principal principal
    ) {
        return ResponseEntity.ok(prestamoService.registrarDelivery(principal.getName(), idPrestamo, request));
    }

    @GetMapping("/mis-prestamos")
    public ResponseEntity<List<PrestamoResumenResponse>> listarMisPrestamos(Principal principal) {
        return ResponseEntity.ok(prestamoService.listarMisPrestamos(principal.getName()));
    }

    @GetMapping("/empleado/mis-prestamos")
    public ResponseEntity<List<PrestamoResumenResponse>> listarPrestamosDelEmpleado(Principal principal) {
        return ResponseEntity.ok(prestamoService.listarPrestamosDelEmpleado(principal.getName()));
    }

    @GetMapping("/usuario/{numeroDocumento}")
    public ResponseEntity<List<PrestamoResumenResponse>> buscarPrestamosPorUsuario(@PathVariable String numeroDocumento) {
        return ResponseEntity.ok(prestamoService.buscarPrestamosPorUsuario(numeroDocumento));
    }

    @GetMapping("/devoluciones/usuario/{numeroDocumento}")
    public ResponseEntity<List<PrestamoResumenResponse>> buscarPrestamosParaDevolucion(@PathVariable String numeroDocumento) {
        return ResponseEntity.ok(prestamoService.buscarPrestamosParaDevolucion(numeroDocumento));
    }

    @GetMapping("/reservas/usuarios")
    public ResponseEntity<List<UsuarioResumen>> listarUsuariosConReservas() {
        return ResponseEntity.ok(prestamoService.listarUsuariosConReservasActivas());
    }

    @GetMapping("/activos/count")
    public ResponseEntity<Integer> contarPrestamosActivos() {
        return ResponseEntity.ok(prestamoService.contarPrestamosActivos());
    }

    @GetMapping("/activos/usuarios")
    public ResponseEntity<List<UsuarioResumen>> listarUsuariosConPrestamosActivos() {
        return ResponseEntity.ok(prestamoService.listarUsuariosConPrestamosActivos());
    }

    @PostMapping("/recordatorios")
    public ResponseEntity<Integer> enviarRecordatorios() {
        return ResponseEntity.ok(prestamoService.enviarRecordatorios());
    }

    @GetMapping("/multas")
    public ResponseEntity<List<MultaResponse>> listarMultas() {
        return ResponseEntity.ok(prestamoService.listarMultas());
    }

    @GetMapping("/mis-multas")
    public ResponseEntity<List<MultaResponse>> listarMisMultas(Principal principal) {
        return ResponseEntity.ok(prestamoService.listarMisMultas(principal.getName()));
    }

    @PutMapping("/multas/{idMulta}/pagar")
    public ResponseEntity<MultaResponse> pagarMulta(@PathVariable Integer idMulta, @RequestBody PagoRequest request, Principal principal) {
        return ResponseEntity.ok(prestamoService.pagarMulta(idMulta, request, principal.getName()));
    }

    @PutMapping("/delivery/{idDelivery}/pagar")
    public ResponseEntity<PrestamoResumenResponse> pagarDelivery(@PathVariable Integer idDelivery, @RequestBody PagoRequest request, Principal principal) {
        return ResponseEntity.ok(prestamoService.pagarDelivery(idDelivery, request, principal.getName()));
    }

    @PutMapping("/reservas/{idReserva}/delivery/pagar")
    public ResponseEntity<Void> pagarDeliveryReserva(@PathVariable Integer idReserva, @RequestBody PagoRequest request, Principal principal) {
        prestamoService.pagarDeliveryReserva(idReserva, request, principal.getName());
        return ResponseEntity.ok().build();
    }

    @PutMapping("/{idPrestamo}/entregar")
    public ResponseEntity<PrestamoResumenResponse> marcarEntregado(@PathVariable Integer idPrestamo) {
        return ResponseEntity.ok(prestamoService.marcarEntregado(idPrestamo));
    }

    @PutMapping("/reservas/{idReserva}/confirmar")
    public ResponseEntity<PrestamoResumenResponse> confirmarReserva(@PathVariable Integer idReserva, Principal principal) {
        return ResponseEntity.ok(prestamoService.confirmarReserva(idReserva, principal.getName()));
    }

    @PutMapping("/reservas/{idReserva}/cancelar")
    public ResponseEntity<PrestamoResumenResponse> cancelarReserva(@PathVariable Integer idReserva) {
        return ResponseEntity.ok(prestamoService.cancelarReserva(idReserva));
    }

    @PostMapping("/{idPrestamo}/devolucion")
    public ResponseEntity<DevolucionResponse> registrarDevolucion(
            @PathVariable Integer idPrestamo,
            @RequestBody DevolucionRequest request
    ) {
        return ResponseEntity.ok(prestamoService.registrarDevolucion(idPrestamo, request));
    }
}
