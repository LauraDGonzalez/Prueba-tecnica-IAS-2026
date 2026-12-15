package com.bancoandinodefomento.transferencias.model;

public enum CommitResult {
    COMMITTED,
    ACCOUNT_CHANGED,
    IDEMPOTENCY_KEY_EXISTS
}
