package com.bancoandinodefomento.transferencias.api.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;

public final class MovementResponse {
    private final String id;
    private final String accountNumber;
    private final String transferId;
    private final String type;
    private final String value;
    private final String resultingBalance;
    private final Instant occurredAt;

    public MovementResponse(String id, String accountNumber, String transferId, String type,
                            String value, String resultingBalance, Instant occurredAt) {
        this.id = id;
        this.accountNumber = accountNumber;
        this.transferId = transferId;
        this.type = type;
        this.value = value;
        this.resultingBalance = resultingBalance;
        this.occurredAt = occurredAt;
    }

    public String getId() {
        return id;
    }

    @JsonProperty("cuenta")
    public String getAccountNumber() {
        return accountNumber;
    }

    @JsonProperty("transferencia_id")
    public String getTransferId() {
        return transferId;
    }

    @JsonProperty("tipo")
    public String getType() {
        return type;
    }

    @JsonProperty("valor")
    public String getValue() {
        return value;
    }

    @JsonProperty("saldo_contable_resultante")
    public String getResultingBalance() {
        return resultingBalance;
    }

    @JsonProperty("fecha_hora_utc")
    public Instant getOccurredAt() {
        return occurredAt;
    }
}
