package com.biblioteca.models;

public class AdminMonthlyAnalyticsDTO {
    private String periodo;
    private int prestamos;
    private int devoluciones;
    private int multas;

    public AdminMonthlyAnalyticsDTO(String periodo, int prestamos, int devoluciones, int multas) {
        this.periodo = periodo;
        this.prestamos = prestamos;
        this.devoluciones = devoluciones;
        this.multas = multas;
    }

    public String getPeriodo() { return periodo; }
    public int getPrestamos() { return prestamos; }
    public int getDevoluciones() { return devoluciones; }
    public int getMultas() { return multas; }
}
