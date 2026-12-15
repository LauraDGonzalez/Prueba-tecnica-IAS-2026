package com.bancoandinodefomento.transferencias.api.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;

public final class TransferDetailsResponse {
    private final String id;
    private final String sourceAccount;
    private final String destinationEntity;
    private final String destinationAccount;
    private final String amount;
    private final String gmf;
    private final String status;
    private final String ripiReference;
    private final Instant createdAt;

    public TransferDetailsResponse(String id, String sourceAccount, String destinationEntity,
                                   String destinationAccount, String amount, String gmf, String status,
                                   String ripiReference, Instant createdAt) {
        this.id = id;
        this.sourceAccount = sourceAccount;
        this.destinationEntity = destinationEntity;
        this.destinationAccount = destinationAccount;
        this.amount = amount;
        this.gmf = gmf;
        this.status = status;
        this.ripiReference = ripiReference;
        this.createdAt = createdAt;
    }

    public String getId() {
        return id;
    }

    @JsonProperty("cuenta_origen")
    public String getSourceAccount() {
        return sourceAccount;
    }

    @JsonProperty("entidad_destino")
    public String getDestinationEntity() {
        return destinationEntity;
    }

    @JsonProperty("cuenta_destino")
    public String getDestinationAccount() {
        return destinationAccount;
    }

    @JsonProperty("monto")
    public String getAmount() {
        return amount;
    }

    public String getGmf() {
        return gmf;
    }

    @JsonProperty("estado")
    public String getStatus() {
        return status;
    }

    @JsonProperty("referencia_ripi")
    public String getRipiReference() {
        return ripiReference;
    }

    @JsonProperty("creada_en_utc")
    public Instant getCreatedAt() {
        return createdAt;
    }
}
