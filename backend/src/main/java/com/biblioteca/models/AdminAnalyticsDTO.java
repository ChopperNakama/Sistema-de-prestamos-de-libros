package com.biblioteca.models;

import java.math.BigDecimal;
import java.util.List;

public class AdminAnalyticsDTO {
    private int totalPrestamos;
    private int totalDevoluciones;
    private int totalMultas;
    private BigDecimal montoMultasPendientes;
    private BigDecimal montoMultasPagadas;
    private List<AdminMonthlyAnalyticsDTO> mensual;

    public AdminAnalyticsDTO(
            int totalPrestamos,
            int totalDevoluciones,
            int totalMultas,
            BigDecimal montoMultasPendientes,
            BigDecimal montoMultasPagadas,
            List<AdminMonthlyAnalyticsDTO> mensual
    ) {
        this.totalPrestamos = totalPrestamos;
        this.totalDevoluciones = totalDevoluciones;
        this.totalMultas = totalMultas;
        this.montoMultasPendientes = montoMultasPendientes;
        this.montoMultasPagadas = montoMultasPagadas;
        this.mensual = mensual;
    }

    public int getTotalPrestamos() { return totalPrestamos; }
    public int getTotalDevoluciones() { return totalDevoluciones; }
    public int getTotalMultas() { return totalMultas; }
    public BigDecimal getMontoMultasPendientes() { return montoMultasPendientes; }
    public BigDecimal getMontoMultasPagadas() { return montoMultasPagadas; }
    public List<AdminMonthlyAnalyticsDTO> getMensual() { return mensual; }
}
