package com.biblioteca.models;

import java.math.BigDecimal;
import java.time.LocalDate;

public class DevolucionResponse {
    private Integer idDevolucion;
    private Integer idPrestamo;
    private LocalDate fechaDevolucion;
    private String estadoLibro;
    private boolean multaGenerada;
    private BigDecimal montoMulta;
    private String motivoMulta;
    private String message;

    public DevolucionResponse(
            Integer idDevolucion,
            Integer idPrestamo,
            LocalDate fechaDevolucion,
            String estadoLibro,
            boolean multaGenerada,
            BigDecimal montoMulta,
            String motivoMulta,
            String message
    ) {
        this.idDevolucion = idDevolucion;
        this.idPrestamo = idPrestamo;
        this.fechaDevolucion = fechaDevolucion;
        this.estadoLibro = estadoLibro;
        this.multaGenerada = multaGenerada;
        this.montoMulta = montoMulta;
        this.motivoMulta = motivoMulta;
        this.message = message;
    }

    public Integer getIdDevolucion() { return idDevolucion; }
    public Integer getIdPrestamo() { return idPrestamo; }
    public LocalDate getFechaDevolucion() { return fechaDevolucion; }
    public String getEstadoLibro() { return estadoLibro; }
    public boolean isMultaGenerada() { return multaGenerada; }
    public BigDecimal getMontoMulta() { return montoMulta; }
    public String getMotivoMulta() { return motivoMulta; }
    public String getMessage() { return message; }
}
