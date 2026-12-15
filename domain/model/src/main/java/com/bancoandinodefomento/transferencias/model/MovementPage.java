package com.bancoandinodefomento.transferencias.model;

import java.util.List;

public final class MovementPage {
    private final List<Movement> movements;
    private final String nextCursor;

    public MovementPage(List<Movement> movements, String nextCursor) {
        this.movements = List.copyOf(movements);
        this.nextCursor = nextCursor;
    }

    public List<Movement> getMovements() {
        return movements;
    }

    public String getNextCursor() {
        return nextCursor;
    }
}
