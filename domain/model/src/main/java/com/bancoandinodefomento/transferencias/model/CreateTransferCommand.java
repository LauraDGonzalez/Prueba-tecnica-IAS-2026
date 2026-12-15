package com.bancoandinodefomento.transferencias.model;

import java.math.BigDecimal;
import java.util.Objects;

public final class CreateTransferCommand {
    private final String idempotencyKey;
    private final String sourceAccount;
    private final String destinationEntity;
    private final String destinationAccount;
    private final BigDecimal amount;

    public CreateTransferCommand(String idempotencyKey, String sourceAccount, String destinationEntity,
                                 String destinationAccount, BigDecimal amount) {
        this.idempotencyKey = Objects.requireNonNull(idempotencyKey);
        this.sourceAccount = Objects.requireNonNull(sourceAccount);
        this.destinationEntity = Objects.requireNonNull(destinationEntity);
        this.destinationAccount = Objects.requireNonNull(destinationAccount);
        this.amount = Objects.requireNonNull(amount);
    }

    public String bodyFingerprint() {
        return String.join("|", sourceAccount, destinationEntity, destinationAccount,
                amount.stripTrailingZeros().toPlainString());
    }

    public String getIdempotencyKey() {
        return idempotencyKey;
    }

    public String getSourceAccount() {
        return sourceAccount;
    }

    public String getDestinationEntity() {
        return destinationEntity;
    }

    public String getDestinationAccount() {
        return destinationAccount;
    }

    public BigDecimal getAmount() {
        return amount;
    }
}
