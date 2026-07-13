package com.biblioteca.models;

import java.math.BigDecimal;
import java.time.LocalDate;

public class MultaResponse {
    private Integer idMulta;
    private Integer idPrestamo;
    private Integer idUsuario;
    private String usuario;
    private String numeroDocumento;
    private String titulo;
    private String codigoBarras;
    private LocalDate fechaDevolucion;
    private BigDecimal monto;
    private String motivo;
    private String estado;

    public MultaResponse(
            Integer idMulta,
            Integer idPrestamo,
            Integer idUsuario,
            String usuario,
            String numeroDocumento,
            String titulo,
            String codigoBarras,
            LocalDate fechaDevolucion,
            BigDecimal monto,
            String motivo,
            String estado
    ) {
        this.idMulta = idMulta;
        this.idPrestamo = idPrestamo;
        this.idUsuario = idUsuario;
        this.usuario = usuario;
        this.numeroDocumento = numeroDocumento;
        this.titulo = titulo;
        this.codigoBarras = codigoBarras;
        this.fechaDevolucion = fechaDevolucion;
        this.monto = monto;
        this.motivo = motivo;
        this.estado = estado;
    }

    public Integer getIdMulta() { return idMulta; }
    public Integer getIdPrestamo() { return idPrestamo; }
    public Integer getIdUsuario() { return idUsuario; }
    public String getUsuario() { return usuario; }
    public String getNumeroDocumento() { return numeroDocumento; }
    public String getTitulo() { return titulo; }
    public String getCodigoBarras() { return codigoBarras; }
    public LocalDate getFechaDevolucion() { return fechaDevolucion; }
    public BigDecimal getMonto() { return monto; }
    public String getMotivo() { return motivo; }
    public String getEstado() { return estado; }
}
