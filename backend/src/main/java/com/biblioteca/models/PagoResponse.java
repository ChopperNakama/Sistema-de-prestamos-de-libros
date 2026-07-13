package com.biblioteca.models;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class PagoResponse {
    private Integer idPago;
    private BigDecimal monto;
    private String metodoPago;
    private String numeroTarjeta;
    private String titular;
    private String estado;
    private LocalDateTime fechaPago;
    private String mensaje;

    public PagoResponse(Integer idPago, BigDecimal monto, String metodoPago,
                        String numeroTarjeta, String titular, String estado,
                        LocalDateTime fechaPago, String mensaje) {
        this.idPago = idPago;
        this.monto = monto;
        this.metodoPago = metodoPago;
        this.numeroTarjeta = numeroTarjeta;
        this.titular = titular;
        this.estado = estado;
        this.fechaPago = fechaPago;
        this.mensaje = mensaje;
    }

    public Integer getIdPago() { return idPago; }
    public BigDecimal getMonto() { return monto; }
    public String getMetodoPago() { return metodoPago; }
    public String getNumeroTarjeta() { return numeroTarjeta; }
    public String getTitular() { return titular; }
    public String getEstado() { return estado; }
    public LocalDateTime getFechaPago() { return fechaPago; }
    public String getMensaje() { return mensaje; }
}
