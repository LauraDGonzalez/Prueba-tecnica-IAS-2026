package com.bancoandinodefomento.transferencias.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

public final class Transfer {
    private final String id;
    private final String sourceAccount;
    private final String destinationEntity;
    private final String destinationAccount;
    private final BigDecimal amount;
    private final BigDecimal gmf;
    private final TransferStatus status;
    private final String ripiReference;
    private final Instant createdAt;

    public Transfer(String id, String sourceAccount, String destinationEntity, String destinationAccount,
                    BigDecimal amount, BigDecimal gmf, TransferStatus status, String ripiReference,
                    Instant createdAt) {
        this.id = Objects.requireNonNull(id);
        this.sourceAccount = Objects.requireNonNull(sourceAccount);
        this.destinationEntity = Objects.requireNonNull(destinationEntity);
        this.destinationAccount = Objects.requireNonNull(destinationAccount);
        this.amount = Objects.requireNonNull(amount);
        this.gmf = Objects.requireNonNull(gmf);
        this.status = Objects.requireNonNull(status);
        this.ripiReference = ripiReference;
        this.createdAt = Objects.requireNonNull(createdAt);
    }

    public String getId() {
        return id;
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

    public BigDecimal getGmf() {
        return gmf;
    }

    public TransferStatus getStatus() {
        return status;
    }

    public String getRipiReference() {
        return ripiReference;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
