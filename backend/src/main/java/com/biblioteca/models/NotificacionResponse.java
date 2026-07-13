package com.biblioteca.models;

import java.time.LocalDateTime;

public class NotificacionResponse {
    private Integer idNotificacion;
    private String mensaje;
    private LocalDateTime fecha;
    private String tipo;
    private String estado;

    public NotificacionResponse(Integer idNotificacion, String mensaje, LocalDateTime fecha, String tipo, String estado) {
        this.idNotificacion = idNotificacion;
        this.mensaje = mensaje;
        this.fecha = fecha;
        this.tipo = tipo;
        this.estado = estado;
    }

    public Integer getIdNotificacion() { return idNotificacion; }
    public String getMensaje() { return mensaje; }
    public LocalDateTime getFecha() { return fecha; }
    public String getTipo() { return tipo; }
    public String getEstado() { return estado; }
}
