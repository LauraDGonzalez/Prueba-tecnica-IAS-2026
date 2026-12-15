package com.bancoandinodefomento.transferencias.model;

public enum MovementType {
    CONSIGNMENT_CREDIT("CREDITO_CONSIGNACION"),
    TRANSFER_DEBIT("DEBITO_TRANSFERENCIA"),
    GMF_DEBIT("DEBITO_GMF"),
    TRANSFER_REVERSAL_CREDIT("CREDITO_REVERSO"),
    GMF_REVERSAL_CREDIT("CREDITO_REVERSO_GMF");

    private final String apiValue;

    MovementType(String apiValue) {
        this.apiValue = apiValue;
    }

    public String apiValue() {
        return apiValue;
    }
}
