package com.biblioteca.models;

public class EjemplarResponse {
    private Integer idEjemplar;
    private Integer idLibro;
    private String codigoBarras;
    private String estado;
    private String ubicacion;

    public EjemplarResponse(Integer idEjemplar, Integer idLibro, String codigoBarras, String estado, String ubicacion) {
        this.idEjemplar = idEjemplar;
        this.idLibro = idLibro;
        this.codigoBarras = codigoBarras;
        this.estado = estado;
        this.ubicacion = ubicacion;
    }

    public Integer getIdEjemplar() { return idEjemplar; }
    public Integer getIdLibro() { return idLibro; }
    public String getCodigoBarras() { return codigoBarras; }
    public String getEstado() { return estado; }
    public String getUbicacion() { return ubicacion; }
}
