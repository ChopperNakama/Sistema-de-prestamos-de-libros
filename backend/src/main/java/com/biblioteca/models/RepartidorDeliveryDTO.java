package com.biblioteca.models;

import java.time.LocalDateTime;

public class RepartidorDeliveryDTO {
    private Integer idDelivery;
    private Integer idPrestamo;
    private Integer idEjemplar;
    private String usuario;
    private String telefono;
    private String titulo;
    private String codigoBarras;
    private String direccion;
    private String referencia;
    private String distrito;
    private String ciudad;
    private LocalDateTime fechaEntrega;
    private String estado;
    private String repartidor;

    public RepartidorDeliveryDTO(Integer idDelivery, Integer idPrestamo, Integer idEjemplar, String usuario, String telefono,
                                 String titulo, String codigoBarras, String direccion, String referencia,
                                 String distrito, String ciudad, LocalDateTime fechaEntrega, String estado,
                                 String repartidor) {
        this.idDelivery = idDelivery;
        this.idPrestamo = idPrestamo;
        this.idEjemplar = idEjemplar;
        this.usuario = usuario;
        this.telefono = telefono;
        this.titulo = titulo;
        this.codigoBarras = codigoBarras;
        this.direccion = direccion;
        this.referencia = referencia;
        this.distrito = distrito;
        this.ciudad = ciudad;
        this.fechaEntrega = fechaEntrega;
        this.estado = estado;
        this.repartidor = repartidor;
    }

    public Integer getIdDelivery() { return idDelivery; }
    public Integer getIdPrestamo() { return idPrestamo; }
    public Integer getIdEjemplar() { return idEjemplar; }
    public String getUsuario() { return usuario; }
    public String getTelefono() { return telefono; }
    public String getTitulo() { return titulo; }
    public String getCodigoBarras() { return codigoBarras; }
    public String getDireccion() { return direccion; }
    public String getReferencia() { return referencia; }
    public String getDistrito() { return distrito; }
    public String getCiudad() { return ciudad; }
    public LocalDateTime getFechaEntrega() { return fechaEntrega; }
    public String getEstado() { return estado; }
    public String getRepartidor() { return repartidor; }
}
