package com.bancoandinodefomento.transferencias.transferstore;

import com.bancoandinodefomento.transferencias.model.Account;
import com.bancoandinodefomento.transferencias.model.CommitResult;
import com.bancoandinodefomento.transferencias.model.IdempotencyRecord;
import com.bancoandinodefomento.transferencias.model.Movement;
import com.bancoandinodefomento.transferencias.model.MovementType;
import com.bancoandinodefomento.transferencias.model.Transfer;
import com.bancoandinodefomento.transferencias.model.TransferStatus;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.YearMonth;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InMemoryTransferRepositoryTest {
    private static final Clock CLOCK =
            Clock.fixed(Instant.parse("2026-12-14T12:00:00Z"), ZoneOffset.UTC);

    @Test
    void loadsAllEightAccountsAndAvailableBalanceInputs() {
        InMemoryTransferRepository repository = new InMemoryTransferRepository(CLOCK);

        assertEquals(8, List.of("4510000117", "4510000224", "4510000331", "4510000448",
                "4510000555", "4510000662", "4510000779", "4510000886").stream()
                .filter(number -> repository.findAccountByNumber(number).isPresent())
                .count());
        assertEquals(new BigDecimal("5250000.00"),
                repository.findAccountByNumber("4510000117").orElseThrow().availableBalance());
        assertEquals(new BigDecimal("600000.00"),
                repository.findAccountByNumber("4510000224").orElseThrow().availableBalance());
        assertEquals(new BigDecimal("8800000.00"),
                repository.findAccountByNumber("4510000331").orElseThrow().availableBalance());
    }

    @Test
    void loadsSixTransfersAndSixImmutableMovements() {
        InMemoryTransferRepository repository = new InMemoryTransferRepository(CLOCK);

        long transferCount = List.of("4510000117", "4510000224", "4510000331",
                        "4510000662", "4510000779").stream()
                .mapToLong(number -> repository.findTransfersByAccount(number).size())
                .sum();
        long movementCount = List.of("4510000117", "4510000224", "4510000331",
                        "4510000662", "4510000779").stream()
                .mapToLong(number -> repository.findMovementsByAccount(number).size())
                .sum();

        assertEquals(6, transferCount);
        assertEquals(6, movementCount);
        assertThrows(UnsupportedOperationException.class,
                () -> repository.findMovementsByAccount("4510000117").clear());
    }

    @Test
    void commitsAccountTransferMovementsAndIdempotencyTogether() {
        InMemoryTransferRepository repository = new InMemoryTransferRepository(CLOCK);
        Account account = repository.findAccountByNumber("4510000117").orElseThrow();
        String key = UUID.randomUUID().toString();
        Transfer transfer = new Transfer("TRF-new", account.getNumber(), "1023", "0098765432",
                new BigDecimal("1000"), BigDecimal.ZERO, TransferStatus.PENDING, null,
                CLOCK.instant());
        Account updatedAccount = account.afterTransfer(new BigDecimal("1000"),
                account.getExemptMonthlyAmount().add(new BigDecimal("1000")), YearMonth.now(CLOCK));
        Movement movement = new Movement("MOV-new", account.getNumber(), transfer.getId(),
                MovementType.TRANSFER_DEBIT, new BigDecimal("1000"),
                new BigDecimal("5249000"), CLOCK.instant());
        IdempotencyRecord record = new IdempotencyRecord(key, "same-body", transfer);

        assertEquals(CommitResult.COMMITTED, repository.commitTransfer(account.getVersion(),
                updatedAccount, transfer, List.of(movement), record));
        assertEquals(CommitResult.IDEMPOTENCY_KEY_EXISTS, repository.commitTransfer(account.getVersion(),
                updatedAccount, transfer, List.of(movement), record));
        assertEquals(new BigDecimal("5249000.00"),
                repository.findAccountByNumber(account.getNumber()).orElseThrow().getLedgerBalance());
        assertEquals(3, repository.findMovementsByAccount(account.getNumber()).size());
        assertTrue(repository.findTransferById(transfer.getId()).isPresent());
        assertFalse(repository.findIdempotencyRecord(key).isEmpty());
    }
}
