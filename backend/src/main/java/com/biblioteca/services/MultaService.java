package com.biblioteca.services;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class MultaService {

    private final JdbcTemplate jdbcTemplate;

    public MultaService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public MultaInfo generarSiCorresponde(Integer idDevolucion, LocalDate fechaDevolucion, LocalDate fechaLimite, String estadoLibro, BigDecimal precioLibro) {
        boolean tarde = "ATRASADO".equalsIgnoreCase(estadoLibro) || (fechaLimite != null && fechaDevolucion.isAfter(fechaLimite));
        boolean danado = "DAÑADO".equalsIgnoreCase(estadoLibro);
        boolean perdido = "PERDIDO".equalsIgnoreCase(estadoLibro);

        if (!tarde && !danado && !perdido) {
            return new MultaInfo(false, BigDecimal.ZERO, null);
        }

        BigDecimal base = precioLibro == null || precioLibro.compareTo(BigDecimal.ZERO) <= 0
                ? new BigDecimal("50.00")
                : precioLibro;
        BigDecimal monto = BigDecimal.ZERO;
        String motivo;
        if (perdido) {
            monto = base;
            motivo = tarde ? "RETRASO Y PERDIDO" : "PERDIDO";
        } else if (danado) {
            monto = base.multiply(new BigDecimal("0.50"));
            motivo = tarde ? "RETRASO Y DAÑADO" : "DAÑADO";
        } else {
            monto = base.multiply(new BigDecimal("0.10"));
            motivo = "RETRASO";
        }

        monto = monto.setScale(2, java.math.RoundingMode.HALF_UP);

        jdbcTemplate.update(
                "INSERT INTO multa (id_devolucion, monto, motivo, estado) VALUES (?, ?, ?, ?)",
                idDevolucion,
                monto,
                motivo,
                "PENDIENTE"
        );
        return new MultaInfo(true, monto, motivo);
    }

    public record MultaInfo(boolean generada, BigDecimal monto, String motivo) {
    }
}
