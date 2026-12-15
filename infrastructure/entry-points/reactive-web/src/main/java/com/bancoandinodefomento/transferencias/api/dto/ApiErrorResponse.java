package com.bancoandinodefomento.transferencias.api.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public final class ApiErrorResponse {
    private final String code;
    private final String message;

    public ApiErrorResponse(String code, String message) {
        this.code = code;
        this.message = message;
    }

    @JsonProperty("codigo")
    public String getCode() {
        return code;
    }

    @JsonProperty("mensaje")
    public String getMessage() {
        return message;
    }
}
