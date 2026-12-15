package com.bancoandinodefomento.transferencias.model;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.Objects;

public final class Account {
    private final String number;
    private final String holderDocument;
    private final String holderName;
    private final AccountType type;
    private final AccountStatus status;
    private final BigDecimal ledgerBalance;
    private final BigDecimal fundsInClearing;
    private final BigDecimal garnishedAmount;
    private final boolean gmfExempt;
    private final BigDecimal exemptMonthlyAmount;
    private final YearMonth exemptMonth;
    private final long version;

    public Account(String number, String holderDocument, String holderName, AccountType type,
                   AccountStatus status, BigDecimal ledgerBalance, BigDecimal fundsInClearing,
                   BigDecimal garnishedAmount, boolean gmfExempt, BigDecimal exemptMonthlyAmount,
                   YearMonth exemptMonth, long version) {
        this.number = Objects.requireNonNull(number);
        this.holderDocument = Objects.requireNonNull(holderDocument);
        this.holderName = Objects.requireNonNull(holderName);
        this.type = Objects.requireNonNull(type);
        this.status = Objects.requireNonNull(status);
        this.ledgerBalance = Objects.requireNonNull(ledgerBalance);
        this.fundsInClearing = Objects.requireNonNull(fundsInClearing);
        this.garnishedAmount = Objects.requireNonNull(garnishedAmount);
        this.gmfExempt = gmfExempt;
        this.exemptMonthlyAmount = Objects.requireNonNull(exemptMonthlyAmount);
        this.exemptMonth = Objects.requireNonNull(exemptMonth);
        this.version = version;
    }

    public BigDecimal availableBalance() {
        return ledgerBalance.subtract(fundsInClearing).subtract(garnishedAmount);
    }

    public Account afterTransfer(BigDecimal totalDebit, BigDecimal nextExemptMonthlyAmount,
                                 YearMonth currentMonth) {
        return new Account(number, holderDocument, holderName, type, status,
                ledgerBalance.subtract(totalDebit), fundsInClearing, garnishedAmount,
                gmfExempt, nextExemptMonthlyAmount, currentMonth, version + 1);
    }

    public String getNumber() {
        return number;
    }

    public String getHolderDocument() {
        return holderDocument;
    }

    public String getHolderName() {
        return holderName;
    }

    public AccountType getType() {
        return type;
    }

    public AccountStatus getStatus() {
        return status;
    }

    public BigDecimal getLedgerBalance() {
        return ledgerBalance;
    }

    public BigDecimal getFundsInClearing() {
        return fundsInClearing;
    }

    public BigDecimal getGarnishedAmount() {
        return garnishedAmount;
    }

    public boolean isGmfExempt() {
        return gmfExempt;
    }

    public BigDecimal getExemptMonthlyAmount() {
        return exemptMonthlyAmount;
    }

    public YearMonth getExemptMonth() {
        return exemptMonth;
    }

    public long getVersion() {
        return version;
    }
}
