package com.biblioteca.models;

import java.time.LocalDateTime;

public class RepartidorEstadoDTO {
    private Integer idRepartidor;
    private String estadoOperativo;
    private LocalDateTime fechaEstadoOperativo;
    private Integer entregasPendientes;
    private Integer entregasEnRuta;

    public RepartidorEstadoDTO(Integer idRepartidor, String estadoOperativo, LocalDateTime fechaEstadoOperativo,
                               Integer entregasPendientes, Integer entregasEnRuta) {
        this.idRepartidor = idRepartidor;
        this.estadoOperativo = estadoOperativo;
        this.fechaEstadoOperativo = fechaEstadoOperativo;
        this.entregasPendientes = entregasPendientes;
        this.entregasEnRuta = entregasEnRuta;
    }

    public Integer getIdRepartidor() { return idRepartidor; }
    public String getEstadoOperativo() { return estadoOperativo; }
    public LocalDateTime getFechaEstadoOperativo() { return fechaEstadoOperativo; }
    public Integer getEntregasPendientes() { return entregasPendientes; }
    public Integer getEntregasEnRuta() { return entregasEnRuta; }
}
