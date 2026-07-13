package com.biblioteca.models;

import java.math.BigDecimal;

public class MercadoPagoPreferenceResponse {
    private String preferenceId;
    private String initPoint;
    private String sandboxInitPoint;
    private String externalReference;
    private BigDecimal monto;
    private String mensaje;

    public MercadoPagoPreferenceResponse(String preferenceId, String initPoint, String sandboxInitPoint,
                                         String externalReference, BigDecimal monto, String mensaje) {
        this.preferenceId = preferenceId;
        this.initPoint = initPoint;
        this.sandboxInitPoint = sandboxInitPoint;
        this.externalReference = externalReference;
        this.monto = monto;
        this.mensaje = mensaje;
    }

    public String getPreferenceId() { return preferenceId; }
    public String getInitPoint() { return initPoint; }
    public String getSandboxInitPoint() { return sandboxInitPoint; }
    public String getExternalReference() { return externalReference; }
    public BigDecimal getMonto() { return monto; }
    public String getMensaje() { return mensaje; }
}
