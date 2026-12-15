package com.bancoandinodefomento.transferencias.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import com.fasterxml.jackson.annotation.JsonProperty;

public final class CreateTransferRequest {
    @JsonProperty("cuenta_origen")
    @NotBlank
    @Pattern(regexp = "[0-9]+")
    private String sourceAccount;

    @JsonProperty("entidad_destino")
    @NotBlank
    @Pattern(regexp = "[0-9]+")
    private String destinationEntity;

    @JsonProperty("cuenta_destino")
    @NotBlank
    @Pattern(regexp = "[0-9]+")
    private String destinationAccount;

    @JsonProperty("monto")
    @NotBlank
    @Pattern(regexp = "(?:0|[1-9][0-9]*)(?:\\.00)?")
    private String amount;

    public String getSourceAccount() {
        return sourceAccount;
    }

    public void setSourceAccount(String sourceAccount) {
        this.sourceAccount = sourceAccount;
    }

    public String getDestinationEntity() {
        return destinationEntity;
    }

    public void setDestinationEntity(String destinationEntity) {
        this.destinationEntity = destinationEntity;
    }

    public String getDestinationAccount() {
        return destinationAccount;
    }

    public void setDestinationAccount(String destinationAccount) {
        this.destinationAccount = destinationAccount;
    }

    public String getAmount() {
        return amount;
    }

    public void setAmount(String amount) {
        this.amount = amount;
    }
}
