package com.biblioteca.models;

import java.math.BigDecimal;

public class LibroResponse {
    private Integer idLibro;
    private String titulo;
    private String autor;
    private String editorial;
    private Integer anio;
    private String isbn;
    private String categoria;
    private String imagenUrl;
    private BigDecimal precio;
    private long copiasTotales;
    private long copiasDisponibles;
    private String codigoBarrasDisponible;
    private boolean disponible;

    public LibroResponse(Libro libro, long copiasTotales, long copiasDisponibles, String codigoBarrasDisponible) {
        this.idLibro = libro.getIdLibro();
        this.titulo = libro.getTitulo();
        this.autor = libro.getAutor();
        this.editorial = libro.getEditorial();
        this.anio = libro.getAnio();
        this.isbn = libro.getIsbn();
        this.categoria = libro.getCategoria();
        this.imagenUrl = libro.getImagenUrl();
        this.precio = libro.getPrecio();
        this.copiasTotales = copiasTotales;
        this.copiasDisponibles = copiasDisponibles;
        this.codigoBarrasDisponible = codigoBarrasDisponible;
        this.disponible = copiasDisponibles > 0;
    }

    public Integer getIdLibro() { return idLibro; }
    public String getTitulo() { return titulo; }
    public String getAutor() { return autor; }
    public String getEditorial() { return editorial; }
    public Integer getAnio() { return anio; }
    public String getIsbn() { return isbn; }
    public String getCategoria() { return categoria; }
    public String getImagenUrl() { return imagenUrl; }
    public BigDecimal getPrecio() { return precio; }
    public long getCopiasTotales() { return copiasTotales; }
    public long getCopiasDisponibles() { return copiasDisponibles; }
    public String getCodigoBarrasDisponible() { return codigoBarrasDisponible; }
    public boolean isDisponible() { return disponible; }
}
