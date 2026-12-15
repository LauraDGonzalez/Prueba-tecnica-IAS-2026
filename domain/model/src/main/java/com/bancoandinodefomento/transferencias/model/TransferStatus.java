package com.bancoandinodefomento.transferencias.model;

public enum TransferStatus {
    PENDING("PENDIENTE"),
    SENT("ENVIADA"),
    ACCEPTED("ACEPTADA"),
    REJECTED("RECHAZADA");

    private final String apiValue;

    TransferStatus(String apiValue) {
        this.apiValue = apiValue;
    }

    public String apiValue() {
        return apiValue;
    }
}
