package com.biblioteca.services;

import com.biblioteca.models.MercadoPagoPreferenceResponse;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

@Service
public class MercadoPagoService {

    private static final String PREFERENCES_URL = "https://api.mercadopago.com/checkout/preferences";
    private static final String PAYMENTS_URL = "https://api.mercadopago.com/v1/payments/";
    private static final String PAYMENTS_SEARCH_URL = "https://api.mercadopago.com/v1/payments/search";

    private final RestTemplate restTemplate = new RestTemplate();
    private final String accessToken;
    private final String currency;
    private final String frontendBaseUrl;
    private final boolean autoReturn;

    public MercadoPagoService(
            @Value("${mercadopago.access-token:}") String accessToken,
            @Value("${mercadopago.currency:PEN}") String currency,
            @Value("${mercadopago.frontend-base-url:http://localhost:4200}") String frontendBaseUrl,
            @Value("${mercadopago.auto-return:false}") boolean autoReturn
    ) {
        this.accessToken = accessToken;
        this.currency = currency;
        this.frontendBaseUrl = frontendBaseUrl;
        this.autoReturn = autoReturn;
    }

    public MercadoPagoPreferenceResponse crearPreferencia(String titulo, BigDecimal monto,
                                                          String externalReference, String payerEmail) {
        if (accessToken == null || accessToken.isBlank()) {
            throw new IllegalStateException("Configura MERCADOPAGO_ACCESS_TOKEN para crear pagos de prueba.");
        }

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(accessToken);

        Map<String, Object> body = new HashMap<>();
        body.put("items", List.of(Map.of(
                "title", titulo,
                "quantity", 1,
                "currency_id", currency,
                "unit_price", monto
        )));
        body.put("external_reference", externalReference);
        body.put("back_urls", Map.of(
                "success", frontendBaseUrl + "/inicio",
                "failure", frontendBaseUrl + "/inicio",
                "pending", frontendBaseUrl + "/inicio"
        ));
        if (autoReturn) {
            body.put("auto_return", "approved");
        }

        ResponseEntity<Map> response;
        try {
            response = restTemplate.postForEntity(
                    PREFERENCES_URL,
                    new HttpEntity<>(body, headers),
                    Map.class
            );
        } catch (HttpStatusCodeException ex) {
            String detail = ex.getResponseBodyAsString();
            if (detail == null || detail.isBlank()) {
                detail = ex.getStatusCode().toString();
            }
            throw new IllegalArgumentException("Mercado Pago rechazo la preferencia: " + detail);
        }

        Map<?, ?> data = response.getBody();
        if (data == null || data.get("id") == null) {
            throw new IllegalStateException("Mercado Pago no devolvio una preferencia valida.");
        }

        return new MercadoPagoPreferenceResponse(
                asString(data.get("id")),
                asString(data.get("init_point")),
                asString(data.get("sandbox_init_point")),
                externalReference,
                monto,
                "Preferencia de pago creada."
        );
    }

    public MercadoPagoPaymentInfo consultarPago(String paymentId) {
        if (accessToken == null || accessToken.isBlank()) {
            throw new IllegalStateException("Configura MERCADOPAGO_ACCESS_TOKEN para consultar pagos.");
        }
        if (paymentId == null || paymentId.isBlank()) {
            throw new IllegalArgumentException("No se recibio el codigo de pago de Mercado Pago.");
        }

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(accessToken);

        try {
            ResponseEntity<Map> response = restTemplate.exchange(
                    PAYMENTS_URL + paymentId,
                    org.springframework.http.HttpMethod.GET,
                    new HttpEntity<>(headers),
                    Map.class
            );

            Map<?, ?> data = response.getBody();
            if (data == null) {
                throw new IllegalStateException("Mercado Pago no devolvio datos del pago.");
            }

            return new MercadoPagoPaymentInfo(
                    asString(data.get("id")),
                    asString(data.get("status")),
                    asString(data.get("external_reference"))
            );
        } catch (HttpStatusCodeException ex) {
            String detail = ex.getResponseBodyAsString();
            if (detail == null || detail.isBlank()) {
                detail = ex.getStatusCode().toString();
            }
            throw new IllegalArgumentException("No se pudo consultar el pago en Mercado Pago: " + detail);
        }
    }

    public MercadoPagoPaymentInfo consultarPagoAprobadoPorReferencia(String externalReference) {
        if (accessToken == null || accessToken.isBlank()) {
            throw new IllegalStateException("Configura MERCADOPAGO_ACCESS_TOKEN para consultar pagos.");
        }
        if (externalReference == null || externalReference.isBlank()) {
            throw new IllegalArgumentException("No se recibio la referencia del pago de Mercado Pago.");
        }

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(accessToken);

        String url = UriComponentsBuilder
                .fromHttpUrl(PAYMENTS_SEARCH_URL)
                .queryParam("external_reference", externalReference)
                .toUriString();

        try {
            ResponseEntity<Map> response = restTemplate.exchange(
                    url,
                    org.springframework.http.HttpMethod.GET,
                    new HttpEntity<>(headers),
                    Map.class
            );

            Map<?, ?> data = response.getBody();
            Object resultsValue = data == null ? null : data.get("results");
            if (!(resultsValue instanceof List<?> results)) {
                return null;
            }

            for (Object item : results) {
                if (!(item instanceof Map<?, ?> payment)) {
                    continue;
                }
                String status = asString(payment.get("status"));
                if ("approved".equalsIgnoreCase(status)) {
                    return new MercadoPagoPaymentInfo(
                            asString(payment.get("id")),
                            status,
                            asString(payment.get("external_reference"))
                    );
                }
            }

            return null;
        } catch (HttpStatusCodeException ex) {
            String detail = ex.getResponseBodyAsString();
            if (detail == null || detail.isBlank()) {
                detail = ex.getStatusCode().toString();
            }
            throw new IllegalArgumentException("No se pudo buscar el pago en Mercado Pago: " + detail);
        }
    }

    private String asString(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    public record MercadoPagoPaymentInfo(String id, String status, String externalReference) {
    }
}
