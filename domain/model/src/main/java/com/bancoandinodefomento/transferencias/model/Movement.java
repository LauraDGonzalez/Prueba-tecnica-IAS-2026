package com.bancoandinodefomento.transferencias.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

public final class Movement {
    private final String id;
    private final String accountNumber;
    private final String transferId;
    private final MovementType type;
    private final BigDecimal value;
    private final BigDecimal resultingLedgerBalance;
    private final Instant occurredAt;

    public Movement(String id, String accountNumber, String transferId, MovementType type,
                    BigDecimal value, BigDecimal resultingLedgerBalance, Instant occurredAt) {
        this.id = Objects.requireNonNull(id);
        this.accountNumber = Objects.requireNonNull(accountNumber);
        this.transferId = transferId;
        this.type = Objects.requireNonNull(type);
        this.value = Objects.requireNonNull(value);
        this.resultingLedgerBalance = Objects.requireNonNull(resultingLedgerBalance);
        this.occurredAt = Objects.requireNonNull(occurredAt);
    }

    public String getId() {
        return id;
    }

    public String getAccountNumber() {
        return accountNumber;
    }

    public String getTransferId() {
        return transferId;
    }

    public MovementType getType() {
        return type;
    }

    public BigDecimal getValue() {
        return value;
    }

    public BigDecimal getResultingLedgerBalance() {
        return resultingLedgerBalance;
    }

    public Instant getOccurredAt() {
        return occurredAt;
    }
}
