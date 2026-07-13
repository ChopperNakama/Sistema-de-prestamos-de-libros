package com.biblioteca.models;

import java.time.LocalDate;

public class PrestamoResponse {
    private Integer idPrestamo;
    private Integer idReserva;
    private Integer idLibro;
    private Integer idEjemplar;
    private String codigoBarras;
    private String titulo;
    private LocalDate fechaPrestamo;
    private LocalDate fechaLimite;
    private String estado;
    private String message;

    public PrestamoResponse(
            Integer idPrestamo,
            Integer idReserva,
            Integer idLibro,
            Integer idEjemplar,
            String codigoBarras,
            String titulo,
            LocalDate fechaPrestamo,
            LocalDate fechaLimite,
            String estado,
            String message
    ) {
        this.idPrestamo = idPrestamo;
        this.idReserva = idReserva;
        this.idLibro = idLibro;
        this.idEjemplar = idEjemplar;
        this.codigoBarras = codigoBarras;
        this.titulo = titulo;
        this.fechaPrestamo = fechaPrestamo;
        this.fechaLimite = fechaLimite;
        this.estado = estado;
        this.message = message;
    }

    public Integer getIdPrestamo() {
        return idPrestamo;
    }

    public Integer getIdReserva() {
        return idReserva;
    }

    public Integer getIdLibro() {
        return idLibro;
    }

    public Integer getIdEjemplar() {
        return idEjemplar;
    }

    public String getCodigoBarras() {
        return codigoBarras;
    }

    public String getTitulo() {
        return titulo;
    }

    public LocalDate getFechaPrestamo() {
        return fechaPrestamo;
    }

    public LocalDate getFechaLimite() {
        return fechaLimite;
    }

    public String getEstado() {
        return estado;
    }

    public String getMessage() {
        return message;
    }
}
