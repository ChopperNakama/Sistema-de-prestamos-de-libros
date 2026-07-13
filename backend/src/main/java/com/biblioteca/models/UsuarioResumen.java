package com.biblioteca.models;

public class UsuarioResumen {
    private Integer idUsuario;
    private String numeroDocumento;
    private String nombre;
    private String apellido;

    public UsuarioResumen(Integer idUsuario, String numeroDocumento, String nombre, String apellido) {
        this.idUsuario = idUsuario;
        this.numeroDocumento = numeroDocumento;
        this.nombre = nombre;
        this.apellido = apellido;
    }

    public Integer getIdUsuario() { return idUsuario; }
    public String getNumeroDocumento() { return numeroDocumento; }
    public String getNombre() { return nombre; }
    public String getApellido() { return apellido; }
}
