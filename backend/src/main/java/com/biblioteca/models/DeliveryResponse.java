package com.biblioteca.models;

public class DeliveryResponse {
    private Integer idDelivery;
    private Integer idPrestamo;
    private String estado;
    private String message;

    public DeliveryResponse(Integer idDelivery, Integer idPrestamo, String estado, String message) {
        this.idDelivery = idDelivery;
        this.idPrestamo = idPrestamo;
        this.estado = estado;
        this.message = message;
    }

    public Integer getIdDelivery() {
        return idDelivery;
    }

    public Integer getIdPrestamo() {
        return idPrestamo;
    }

    public String getEstado() {
        return estado;
    }

    public String getMessage() {
        return message;
    }
}
