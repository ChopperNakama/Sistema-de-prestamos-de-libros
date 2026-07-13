package com.biblioteca.services;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.biblioteca.models.PagoRequest;
import com.biblioteca.models.PagoResponse;

@Service
public class PagoService {

    private final JdbcTemplate jdbcTemplate;

    public PagoService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Transactional
    public PagoResponse procesarPago(Integer idUsuario, String tipo, Integer idReferencia, BigDecimal monto, PagoRequest request) {
        boolean mercadoPago = request != null && "MERCADO_PAGO".equalsIgnoreCase(request.getMetodoPago());
        String cleanNumber = mercadoPago || request.getNumeroTarjeta() == null ? "" : request.getNumeroTarjeta().replaceAll("\\s", "");
        String ultimos4 = mercadoPago ? "MP" : cleanNumber.length() >= 4 ? cleanNumber.substring(cleanNumber.length() - 4) : cleanNumber;
        String metodoPago = mercadoPago ? "MERCADO_PAGO" : "TARJETA";
        String titular = mercadoPago ? "Checkout Pro" : request.getTitular();

        Object idMultaVal = "MULTA".equalsIgnoreCase(tipo) ? idReferencia : null;
        Object idDeliveryVal = "DELIVERY".equalsIgnoreCase(tipo) ? idReferencia : null;
        Object idReservaVal = "RESERVA_DELIVERY".equalsIgnoreCase(tipo) ? idReferencia : null;

        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            var ps = connection.prepareStatement(
                    "INSERT INTO pago (id_usuario, id_multa, id_delivery, id_reserva, monto, metodo_pago, numero_tarjeta, titular, estado, fecha_pago) " +
                    "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                    java.sql.Statement.RETURN_GENERATED_KEYS
            );
            ps.setInt(1, idUsuario);
            if (idMultaVal != null) {
                ps.setInt(2, (Integer) idMultaVal);
            } else {
                ps.setNull(2, java.sql.Types.INTEGER);
            }
            if (idDeliveryVal != null) {
                ps.setInt(3, (Integer) idDeliveryVal);
            } else {
                ps.setNull(3, java.sql.Types.INTEGER);
            }
            if (idReservaVal != null) {
                ps.setInt(4, (Integer) idReservaVal);
            } else {
                ps.setNull(4, java.sql.Types.INTEGER);
            }
            ps.setBigDecimal(5, monto);
            ps.setString(6, metodoPago);
            ps.setString(7, ultimos4);
            ps.setString(8, titular);
            ps.setString(9, "COMPLETADO");
            ps.setTimestamp(10, java.sql.Timestamp.valueOf(LocalDateTime.now()));
            return ps;
        }, keyHolder);

        Integer idPago = keyHolder.getKey().intValue();

        return new PagoResponse(
                idPago,
                monto,
                metodoPago,
                mercadoPago ? request.getMercadoPagoPaymentId() : "****" + ultimos4,
                titular,
                "COMPLETADO",
                LocalDateTime.now(),
                "Pago realizado exitosamente."
        );
    }
}
