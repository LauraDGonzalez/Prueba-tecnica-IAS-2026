package com.bancoandinodefomento.transferencias.model;

import java.util.Objects;

public final class IdempotencyRecord {
    private final String key;
    private final String bodyFingerprint;
    private final Transfer transfer;

    public IdempotencyRecord(String key, String bodyFingerprint, Transfer transfer) {
        this.key = Objects.requireNonNull(key);
        this.bodyFingerprint = Objects.requireNonNull(bodyFingerprint);
        this.transfer = Objects.requireNonNull(transfer);
    }

    public String getKey() {
        return key;
    }

    public String getBodyFingerprint() {
        return bodyFingerprint;
    }

    public Transfer getTransfer() {
        return transfer;
    }
}
