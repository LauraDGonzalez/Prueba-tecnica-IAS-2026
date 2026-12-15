package com.bancoandinodefomento.transferencias.model;

public enum AccountStatus {
    ACTIVE("ACTIVA"),
    BLOCKED("BLOQUEADA"),
    INACTIVE("INACTIVA");

    private final String apiValue;

    AccountStatus(String apiValue) {
        this.apiValue = apiValue;
    }

    public String apiValue() {
        return apiValue;
    }
}
