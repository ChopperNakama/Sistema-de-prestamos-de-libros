package com.biblioteca.models;

import java.time.LocalDate;
import java.util.List;

public class PrestamoRequest {
    private Integer idLibro;
    private List<Integer> idLibros;
    private LocalDate fechaPrestamo;
    private LocalDate fechaLimite;
    private String tipoPrestamo;
    private DeliveryRequest delivery;

    public Integer getIdLibro() {
        return idLibro;
    }

    public void setIdLibro(Integer idLibro) {
        this.idLibro = idLibro;
    }

    public List<Integer> getIdLibros() {
        return idLibros;
    }

    public void setIdLibros(List<Integer> idLibros) {
        this.idLibros = idLibros;
    }

    public LocalDate getFechaPrestamo() {
        return fechaPrestamo;
    }

    public void setFechaPrestamo(LocalDate fechaPrestamo) {
        this.fechaPrestamo = fechaPrestamo;
    }

    public LocalDate getFechaLimite() {
        return fechaLimite;
    }

    public void setFechaLimite(LocalDate fechaLimite) {
        this.fechaLimite = fechaLimite;
    }

    public String getTipoPrestamo() {
        return tipoPrestamo;
    }

    public void setTipoPrestamo(String tipoPrestamo) {
        this.tipoPrestamo = tipoPrestamo;
    }

    public DeliveryRequest getDelivery() {
        return delivery;
    }

    public void setDelivery(DeliveryRequest delivery) {
        this.delivery = delivery;
    }
}
