package com.biblioteca.models;

public class AdminStatsDTO {
    private long usuarios;
    private long empleados;
    private long repartidores;
    private long administradores;
    private long libros;
    private long librosDisponibles;

    public AdminStatsDTO(long usuarios, long empleados, long repartidores, long administradores, long libros, long librosDisponibles) {
        this.usuarios = usuarios;
        this.empleados = empleados;
        this.repartidores = repartidores;
        this.administradores = administradores;
        this.libros = libros;
        this.librosDisponibles = librosDisponibles;
    }

    public long getUsuarios() { return usuarios; }
    public long getEmpleados() { return empleados; }
    public long getRepartidores() { return repartidores; }
    public long getAdministradores() { return administradores; }
    public long getLibros() { return libros; }
    public long getLibrosDisponibles() { return librosDisponibles; }
}

