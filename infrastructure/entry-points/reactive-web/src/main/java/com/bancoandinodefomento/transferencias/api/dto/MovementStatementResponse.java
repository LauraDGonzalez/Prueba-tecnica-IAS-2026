package com.bancoandinodefomento.transferencias.api.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

public final class MovementStatementResponse {
    private final List<MovementResponse> movements;
    private final String nextCursor;

    public MovementStatementResponse(List<MovementResponse> movements, String nextCursor) {
        this.movements = List.copyOf(movements);
        this.nextCursor = nextCursor;
    }

    @JsonProperty("movimientos")
    public List<MovementResponse> getMovements() {
        return movements;
    }

    @JsonProperty("siguiente")
    public String getNextCursor() {
        return nextCursor;
    }
}
