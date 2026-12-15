package com.bancoandinodefomento.transferencias.api.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public final class TransferCreatedResponse {
    private final String id;
    private final String estado;
    private final String monto;
    private final String gmf;

    public TransferCreatedResponse(String id, String estado, String monto, String gmf) {
        this.id = id;
        this.estado = estado;
        this.monto = monto;
        this.gmf = gmf;
    }

    public String getId() {
        return id;
    }

    @JsonProperty("estado")
    public String getEstado() {
        return estado;
    }

    public String getMonto() {
        return monto;
    }

    public String getGmf() {
        return gmf;
    }
}
