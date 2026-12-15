package com.bancoandinodefomento.transferencias.model;

public enum AccountType {
    SAVINGS("AHORROS"),
    CURRENT("CORRIENTE"),
    COLLECTOR("RECAUDADORA");

    private final String apiValue;

    AccountType(String apiValue) {
        this.apiValue = apiValue;
    }

    public String apiValue() {
        return apiValue;
    }
}
