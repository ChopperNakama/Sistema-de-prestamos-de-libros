package com.biblioteca.models;

public class MercadoPagoPreferenceRequest {
    private String tipo;
    private Integer idReferencia;

    public String getTipo() { return tipo; }
    public void setTipo(String tipo) { this.tipo = tipo; }
    public Integer getIdReferencia() { return idReferencia; }
    public void setIdReferencia(Integer idReferencia) { this.idReferencia = idReferencia; }
}
