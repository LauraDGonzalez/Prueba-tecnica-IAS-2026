package com.bancoandinodefomento.transferencias.usecase;

import com.bancoandinodefomento.transferencias.model.Account;
import com.bancoandinodefomento.transferencias.model.CreateTransferCommand;
import com.bancoandinodefomento.transferencias.model.Movement;
import com.bancoandinodefomento.transferencias.model.MovementPage;
import com.bancoandinodefomento.transferencias.model.Transfer;
import com.bancoandinodefomento.transferencias.model.TransferStatus;
import com.bancoandinodefomento.transferencias.model.gateways.TransferRepository;
import com.bancoandinodefomento.transferencias.transferstore.InMemoryTransferRepository;
import org.junit.jupiter.api.Test;
import reactor.test.StepVerifier;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CreateTransferUseCaseTest {
    private static final Clock CLOCK =
            Clock.fixed(Instant.parse("2026-12-14T17:00:00Z"), ZoneOffset.UTC);

    @Test
    void createsPendingExemptTransferAndReturnsOriginalForRetry() {
        InMemoryTransferRepository repository = new InMemoryTransferRepository(CLOCK);
        CreateTransferUseCase useCase = new CreateTransferUseCase(repository, CLOCK);
        CreateTransferCommand command = command("4510000117", "350000.00");
        String owner = "CC 1020456789";
        AtomicReference<Transfer> createdTransfer = new AtomicReference<>();

        StepVerifier.create(useCase.execute(command, owner))
                .assertNext(transfer -> {
                    assertEquals(TransferStatus.PENDING, transfer.getStatus());
                    assertEquals(BigDecimal.ZERO, transfer.getGmf());
                    createdTransfer.set(transfer);
                })
                .verifyComplete();

        StepVerifier.create(useCase.execute(command, owner))
                .expectNextMatches(retry -> retry.getId().equals(createdTransfer.get().getId()))
                .verifyComplete();
        assertEquals(new BigDecimal("4900000.00"),
                repository.findAccountByNumber("4510000117").orElseThrow().getLedgerBalance());
        assertEquals(3, repository.findMovementsByAccount("4510000117").size());
    }

    @Test
    void rejectsReuseOfIdempotencyKeyWithDifferentBody() {
        InMemoryTransferRepository repository = new InMemoryTransferRepository(CLOCK);
        CreateTransferUseCase useCase = new CreateTransferUseCase(repository, CLOCK);
        String key = UUID.randomUUID().toString();

        StepVerifier.create(useCase.execute(command(key, "4510000117", "350000"),
                        "CC 1020456789"))
                .expectNextCount(1)
                .verifyComplete();
        StepVerifier.create(useCase.execute(command(key, "4510000117", "351000"),
                        "CC 1020456789"))
                .expectErrorSatisfies(error -> {
                    assertEquals(IdempotencyConflictException.class, error.getClass());
                })
                .verify();
    }

    @Test
    void calculatesNonExemptGmfAndUpdatesLedgerWithSeparateMovement() {
        InMemoryTransferRepository repository = new InMemoryTransferRepository(CLOCK);
        CreateTransferUseCase useCase = new CreateTransferUseCase(repository, CLOCK);

        StepVerifier.create(useCase.execute(command("4510000331", "1000000"),
                        "CC 43512987"))
                .assertNext(transfer -> assertEquals(new BigDecimal("4000"), transfer.getGmf()))
                .verifyComplete();

        Account account = repository.findAccountByNumber("4510000331").orElseThrow();
        assertEquals(new BigDecimal("11796000.00"), account.getLedgerBalance());
        List<Movement> movements = repository.findMovementsByAccount("4510000331");
        assertEquals(2, movements.size());
        assertEquals(new BigDecimal("11796000.00"),
                movements.get(movements.size() - 1).getResultingLedgerBalance());
    }

    @Test
    void chargesGmfOnlyOnTheExemptThresholdExcessAndRoundsToWholePeso() {
        InMemoryTransferRepository repository = new InMemoryTransferRepository(CLOCK);
        CreateTransferUseCase useCase = new CreateTransferUseCase(repository, CLOCK);

        StepVerifier.create(useCase.execute(command("4510000555", "1000000"),
                        "CC 52123876"))
                .assertNext(transfer -> assertEquals(new BigDecimal("1076"), transfer.getGmf()))
                .verifyComplete();

        assertEquals(new BigDecimal("18600000.00"),
                repository.findAccountByNumber("4510000555").orElseThrow().getExemptMonthlyAmount());
    }

    @Test
    void rejectsInactiveAccountsAndInsufficientAvailableBalance() {
        InMemoryTransferRepository repository = new InMemoryTransferRepository(CLOCK);
        CreateTransferUseCase useCase = new CreateTransferUseCase(repository, CLOCK);

        StepVerifier.create(useCase.execute(command("4510000448", "1000"),
                        "CC 1037612450"))
                .expectErrorMatches(error -> error instanceof TransferRuleException rule
                        && rule.getCode().equals("CUENTA_NO_ACTIVA"))
                .verify();
        StepVerifier.create(useCase.execute(command("4510000224", "600000"),
                        "CC 79855123"))
                .expectErrorMatches(error -> error instanceof TransferRuleException rule
                        && rule.getCode().equals("SALDO_INSUFICIENTE"))
                .verify();
    }

    @Test
    void enforcesDailyLimitIncludingPendingTransfers() {
        InMemoryTransferRepository repository = new InMemoryTransferRepository(CLOCK);
        CreateTransferUseCase useCase = new CreateTransferUseCase(repository, CLOCK);

        StepVerifier.create(useCase.execute(command("4510000662", "10000000"),
                        "NIT 900456123-1"))
                .expectNextCount(1)
                .verifyComplete();
        StepVerifier.create(useCase.execute(command("4510000662", "1"),
                        "NIT 900456123-1"))
                .expectErrorMatches(error -> error instanceof TransferRuleException rule
                        && rule.getCode().equals("LIMITE_DIARIO_EXCEDIDO"))
                .verify();
    }

    @Test
    void paginatesMovementsWithStableTimestampAndIdOrder() {
        TransferRepository repository = new InMemoryTransferRepository(CLOCK);
        GetMovementStatementUseCase useCase = new GetMovementStatementUseCase(repository);
        List<String> movementIds = new ArrayList<>();
        String cursor = null;
        do {
            AtomicReference<MovementPage> pageResult = new AtomicReference<>();
            StepVerifier.create(useCase.execute("4510000224", "CC 79855123",
                            LocalDate.parse("2026-11-18"), LocalDate.parse("2026-11-18"), 1, cursor))
                    .assertNext(page -> {
                        assertEquals(1, page.getMovements().size());
                        pageResult.set(page);
                    })
                    .verifyComplete();
            MovementPage page = pageResult.get();
            movementIds.add(page.getMovements().get(0).getId());
            cursor = page.getNextCursor();
        } while (cursor != null);

        assertEquals(List.of("MOV-88153", "MOV-88152", "MOV-88141", "MOV-88140"), movementIds);
    }

    @Test
    void rejectsFractionalPesoAmounts() {
        CreateTransferUseCase useCase =
                new CreateTransferUseCase(new InMemoryTransferRepository(CLOCK), CLOCK);

        StepVerifier.create(useCase.execute(command("4510000117", "100.50"), "CC 1020456789"))
                .expectErrorMatches(error -> error instanceof TransferRuleException rule
                        && rule.getCode().equals("DATOS_INVALIDOS"))
                .verify();
    }

    private CreateTransferCommand command(String accountNumber, String amount) {
        return command(UUID.randomUUID().toString(), accountNumber, amount);
    }

    private CreateTransferCommand command(String key, String accountNumber, String amount) {
        return new CreateTransferCommand(key, accountNumber, "1023", "0098765432",
                new BigDecimal(amount));
    }
}
