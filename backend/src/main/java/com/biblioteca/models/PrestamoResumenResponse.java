package com.biblioteca.models;

import java.time.LocalDate;
import java.math.BigDecimal;

public class PrestamoResumenResponse {
    private Integer idPrestamo;
    private Integer idReserva;
    private Integer idLibro;
    private Integer idEjemplar;
    private String titulo;
    private String autor;
    private String codigoBarras;
    private LocalDate fechaPrestamo;
    private LocalDate fechaLimite;
    private String tipoPrestamo;
    private String estadoPrestamo;
    private String estadoReserva;
    private LocalDate fechaExpiracion;
    private LocalDate fechaDevolucion;
    private Integer idDelivery;
    private String estadoDelivery;
    private String codigoEntrega;
    private String estadoLibro;
    private String grupoReserva;
    private BigDecimal montoDelivery;

    public PrestamoResumenResponse(
            Integer idPrestamo,
            Integer idReserva,
            Integer idLibro,
            Integer idEjemplar,
            String titulo,
            String autor,
            String codigoBarras,
            LocalDate fechaPrestamo,
            LocalDate fechaLimite,
            String tipoPrestamo,
            String estadoPrestamo,
            String estadoReserva,
            LocalDate fechaExpiracion,
            LocalDate fechaDevolucion,
            Integer idDelivery,
            String estadoDelivery,
            String codigoEntrega,
            String estadoLibro,
            String grupoReserva,
            BigDecimal montoDelivery
    ) {
        this.idPrestamo = idPrestamo;
        this.idReserva = idReserva;
        this.idLibro = idLibro;
        this.idEjemplar = idEjemplar;
        this.titulo = titulo;
        this.autor = autor;
        this.codigoBarras = codigoBarras;
        this.fechaPrestamo = fechaPrestamo;
        this.fechaLimite = fechaLimite;
        this.tipoPrestamo = tipoPrestamo;
        this.estadoPrestamo = estadoPrestamo;
        this.estadoReserva = estadoReserva;
        this.fechaExpiracion = fechaExpiracion;
        this.fechaDevolucion = fechaDevolucion;
        this.idDelivery = idDelivery;
        this.estadoDelivery = estadoDelivery;
        this.codigoEntrega = codigoEntrega;
        this.estadoLibro = estadoLibro;
        this.grupoReserva = grupoReserva;
        this.montoDelivery = montoDelivery;
    }

    public Integer getIdPrestamo() { return idPrestamo; }
    public Integer getIdReserva() { return idReserva; }
    public Integer getIdLibro() { return idLibro; }
    public Integer getIdEjemplar() { return idEjemplar; }
    public String getTitulo() { return titulo; }
    public String getAutor() { return autor; }
    public String getCodigoBarras() { return codigoBarras; }
    public LocalDate getFechaPrestamo() { return fechaPrestamo; }
    public LocalDate getFechaLimite() { return fechaLimite; }
    public String getTipoPrestamo() { return tipoPrestamo; }
    public String getEstadoPrestamo() { return estadoPrestamo; }
    public String getEstadoReserva() { return estadoReserva; }
    public LocalDate getFechaExpiracion() { return fechaExpiracion; }
    public LocalDate getFechaDevolucion() { return fechaDevolucion; }
    public Integer getIdDelivery() { return idDelivery; }
    public String getEstadoDelivery() { return estadoDelivery; }
    public String getCodigoEntrega() { return codigoEntrega; }
    public String getEstadoLibro() { return estadoLibro; }
    public String getGrupoReserva() { return grupoReserva; }
    public BigDecimal getMontoDelivery() { return montoDelivery; }
}
