package com.bancoandinodefomento.transferencias.transferstore;

import com.bancoandinodefomento.transferencias.model.Account;
import com.bancoandinodefomento.transferencias.model.AccountStatus;
import com.bancoandinodefomento.transferencias.model.AccountType;
import com.bancoandinodefomento.transferencias.model.CommitResult;
import com.bancoandinodefomento.transferencias.model.IdempotencyRecord;
import com.bancoandinodefomento.transferencias.model.Movement;
import com.bancoandinodefomento.transferencias.model.MovementType;
import com.bancoandinodefomento.transferencias.model.Transfer;
import com.bancoandinodefomento.transferencias.model.TransferStatus;
import com.bancoandinodefomento.transferencias.model.gateways.TransferRepository;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class InMemoryTransferRepository implements TransferRepository {
    private final Map<String, Account> accounts = new LinkedHashMap<>();
    private final Map<String, Transfer> transfers = new LinkedHashMap<>();
    private final List<Movement> movements = new ArrayList<>();
    private final Map<String, IdempotencyRecord> idempotencyRecords = new LinkedHashMap<>();

    public InMemoryTransferRepository(Clock clock) {
        seedAccounts(YearMonth.from(clock.instant().atZone(ZoneId.of("America/Bogota"))));
        seedTransfers();
        seedMovements();
    }

    @Override
    public synchronized Optional<Account> findAccountByNumber(String accountNumber) {
        return Optional.ofNullable(accounts.get(accountNumber));
    }

    @Override
    public synchronized List<Transfer> findTransfersByAccount(String accountNumber) {
        return transfers.values().stream()
                .filter(transfer -> transfer.getSourceAccount().equals(accountNumber))
                .toList();
    }

    @Override
    public synchronized Optional<Transfer> findTransferById(String transferId) {
        return Optional.ofNullable(transfers.get(transferId));
    }

    @Override
    public synchronized List<Movement> findMovementsByAccount(String accountNumber) {
        return movements.stream()
                .filter(movement -> movement.getAccountNumber().equals(accountNumber))
                .toList();
    }

    @Override
    public synchronized Optional<IdempotencyRecord> findIdempotencyRecord(String key) {
        return Optional.ofNullable(idempotencyRecords.get(key));
    }

    @Override
    public synchronized CommitResult commitTransfer(long expectedAccountVersion, Account updatedAccount,
                                                     Transfer transfer, List<Movement> newMovements,
                                                     IdempotencyRecord idempotencyRecord) {
        if (idempotencyRecords.containsKey(idempotencyRecord.getKey())) {
            return CommitResult.IDEMPOTENCY_KEY_EXISTS;
        }
        Account currentAccount = accounts.get(updatedAccount.getNumber());
        if (currentAccount == null || currentAccount.getVersion() != expectedAccountVersion) {
            return CommitResult.ACCOUNT_CHANGED;
        }
        if (transfers.containsKey(transfer.getId())) {
            return CommitResult.ACCOUNT_CHANGED;
        }

        accounts.put(updatedAccount.getNumber(), updatedAccount);
        transfers.put(transfer.getId(), transfer);
        movements.addAll(List.copyOf(newMovements));
        idempotencyRecords.put(idempotencyRecord.getKey(), idempotencyRecord);
        return CommitResult.COMMITTED;
    }

    private void seedAccounts(YearMonth currentMonth) {
        accounts.put("4510000117", account("4510000117", "CC 1020456789", "Mariana Ospina Ruiz",
                AccountType.SAVINGS, AccountStatus.ACTIVE, "5250000.00", "0.00", "0.00",
                true, "1200000.00", currentMonth));
        accounts.put("4510000224", account("4510000224", "CC 79855123", "Andrés Felipe Cárdenas",
                AccountType.SAVINGS, AccountStatus.ACTIVE, "3100000.00", "2500000.00", "0.00",
                false, "0.00", currentMonth));
        accounts.put("4510000331", account("4510000331", "CC 43512987", "Luz Elena Zapata",
                AccountType.CURRENT, AccountStatus.ACTIVE, "12800000.00", "0.00", "4000000.00",
                false, "0.00", currentMonth));
        accounts.put("4510000448", account("4510000448", "CC 1037612450", "Julián Restrepo Mejía",
                AccountType.SAVINGS, AccountStatus.BLOCKED, "900000.00", "0.00", "0.00",
                true, "0.00", currentMonth));
        accounts.put("4510000555", account("4510000555", "CC 52123876", "Paola Andrea Vélez",
                AccountType.SAVINGS, AccountStatus.ACTIVE, "25000000.00", "0.00", "0.00",
                true, "17600000.00", currentMonth));
        accounts.put("4510000662", account("4510000662", "NIT 900456123-1", "Recaudos Nacionales S.A.S.",
                AccountType.COLLECTOR, AccountStatus.ACTIVE, "1845000000.00", "0.00", "0.00",
                false, "0.00", currentMonth));
        accounts.put("4510000779", account("4510000779", "NIT 901234567-8", "Pagos Ágiles del Valle S.A.",
                AccountType.COLLECTOR, AccountStatus.ACTIVE, "932500000.00", "15000000.00", "0.00",
                false, "0.00", currentMonth));
        accounts.put("4510000886", account("4510000886", "CC 1152698431", "Camilo Ernesto Giraldo",
                AccountType.SAVINGS, AccountStatus.INACTIVE, "150000.00", "0.00", "0.00",
                false, "0.00", currentMonth));
    }

    private Account account(String number, String holderDocument, String holderName, AccountType type,
                            AccountStatus status, String ledgerBalance, String inClearing,
                            String garnished, boolean gmfExempt, String exemptMonthlyAmount,
                            YearMonth currentMonth) {
        return new Account(number, holderDocument, holderName, type, status, money(ledgerBalance),
                money(inClearing), money(garnished), gmfExempt, money(exemptMonthlyAmount),
                currentMonth, 0);
    }

    private void seedTransfers() {
        transfers.put("TRF-20261117-000044", transfer("TRF-20261117-000044", "4510000331", "1023",
                "0012003344", "3000000.00", "12000.00", TransferStatus.ACCEPTED, "BAF26111700000044",
                "2026-11-17T13:20:41Z"));
        transfers.put("TRF-20261118-000101", transfer("TRF-20261118-000101", "4510000117", "1023",
                "0098765432", "350000.00", "0.00", TransferStatus.ACCEPTED, "BAF26111800000101",
                "2026-11-18T14:05:12Z"));
        transfers.put("TRF-20261118-000102", transfer("TRF-20261118-000102", "4510000224", "1047",
                "3300124578", "500000.00", "2000.00", TransferStatus.REJECTED, "BAF26111800000102",
                "2026-11-18T15:40:03Z"));
        transfers.put("TRF-20261118-000103", transfer("TRF-20261118-000103", "4510000331", "1023",
                "0012003344", "1200000.00", "4800.00", TransferStatus.SENT, "BAF26111800000103",
                "2026-11-18T16:02:55Z"));
        transfers.put("TRF-20261119-000001", transfer("TRF-20261119-000001", "4510000662", "1061",
                "7788001122", "6000000.00", "24000.00", TransferStatus.ACCEPTED, "BAF26111900000001",
                "2026-11-19T12:00:07Z"));
        transfers.put("TRF-20261119-000002", transfer("TRF-20261119-000002", "4510000779", "1047",
                "5500987612", "2500000.00", "10000.00", TransferStatus.PENDING, "BAF26111900000002",
                "2026-11-19T12:03:30Z"));
    }

    private Transfer transfer(String id, String sourceAccount, String destinationEntity,
                              String destinationAccount, String amount, String gmf,
                              TransferStatus status, String ripiReference, String createdAt) {
        return new Transfer(id, sourceAccount, destinationEntity, destinationAccount, money(amount),
                money(gmf), status, ripiReference, Instant.parse(createdAt));
    }

    private void seedMovements() {
        movements.add(movement("MOV-88120", "4510000117", null, MovementType.CONSIGNMENT_CREDIT,
                "2000000.00", "5600000.00", "2026-11-18T13:01:09Z"));
        movements.add(movement("MOV-88131", "4510000117", "TRF-20261118-000101",
                MovementType.TRANSFER_DEBIT, "350000.00", "5250000.00", "2026-11-18T14:05:12Z"));
        movements.add(movement("MOV-88140", "4510000224", "TRF-20261118-000102",
                MovementType.TRANSFER_DEBIT, "500000.00", "2600000.00", "2026-11-18T15:40:03Z"));
        movements.add(movement("MOV-88141", "4510000224", "TRF-20261118-000102",
                MovementType.GMF_DEBIT, "2000.00", "2598000.00", "2026-11-18T15:40:03Z"));
        movements.add(movement("MOV-88152", "4510000224", "TRF-20261118-000102",
                MovementType.TRANSFER_REVERSAL_CREDIT, "500000.00", "3098000.00",
                "2026-11-18T15:40:09Z"));
        movements.add(movement("MOV-88153", "4510000224", "TRF-20261118-000102",
                MovementType.GMF_REVERSAL_CREDIT, "2000.00", "3100000.00",
                "2026-11-18T15:40:09Z"));
    }

    private Movement movement(String id, String accountNumber, String transferId, MovementType type,
                              String value, String balance, String occurredAt) {
        return new Movement(id, accountNumber, transferId, type, money(value), money(balance),
                Instant.parse(occurredAt));
    }

    private BigDecimal money(String value) {
        return new BigDecimal(value);
    }
}
