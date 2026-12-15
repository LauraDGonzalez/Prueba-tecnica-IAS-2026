package com.bancoandinodefomento.transferencias.usecase;

import com.bancoandinodefomento.transferencias.model.Account;
import com.bancoandinodefomento.transferencias.model.AccountStatus;
import com.bancoandinodefomento.transferencias.model.AccountType;
import com.bancoandinodefomento.transferencias.model.CommitResult;
import com.bancoandinodefomento.transferencias.model.CreateTransferCommand;
import com.bancoandinodefomento.transferencias.model.IdempotencyRecord;
import com.bancoandinodefomento.transferencias.model.Movement;
import com.bancoandinodefomento.transferencias.model.MovementType;
import com.bancoandinodefomento.transferencias.model.Transfer;
import com.bancoandinodefomento.transferencias.model.TransferStatus;
import com.bancoandinodefomento.transferencias.model.gateways.TransferRepository;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Instant;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static com.bancoandinodefomento.transferencias.usecase.TransferConstants.BUSINESS_ZONE;

public final class CreateTransferUseCase {
    private static final String INVALID_DATA_CODE = "DATOS_INVALIDOS";
    private static final String INSUFFICIENT_BALANCE_CODE = "SALDO_INSUFICIENTE";
    private static final String ACCOUNT_NOT_ACTIVE_CODE = "CUENTA_NO_ACTIVA";
    private static final String DAILY_LIMIT_EXCEEDED_CODE = "LIMITE_DIARIO_EXCEDIDO";
    private static final BigDecimal ZERO = BigDecimal.ZERO;

    private final TransferRepository repository;
    private final Clock clock;

    public CreateTransferUseCase(TransferRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    public Mono<Transfer> execute(CreateTransferCommand command, String customerDocument) {
        return Mono.defer(() -> Mono.just(create(command, customerDocument)));
    }

    private Transfer create(CreateTransferCommand command, String customerDocument) {
        validateCommand(command);
        String fingerprint = command.bodyFingerprint();
        Optional<IdempotencyRecord> existing = repository.findIdempotencyRecord(command.getIdempotencyKey());
        if (existing.isPresent()) {
            return resolveIdempotency(existing.get(), fingerprint);
        }

        Instant createdAt = clock.instant();
        String transferId = "TRF-" + UUID.randomUUID();
        for (int attempt = 0; attempt < TransferConstants.MAX_COMMIT_ATTEMPTS; attempt++) {
            Optional<Account> accountResult = repository.findAccountByNumber(command.getSourceAccount());
            Account account = accountResult.orElseThrow(() ->
                    new TransferRuleException(INVALID_DATA_CODE, TransferMessages.INVALID_DATA));
            if (!account.getHolderDocument().equals(customerDocument)) {
                throw new TransferRuleException(INVALID_DATA_CODE, TransferMessages.INVALID_DATA);
            }
            if (account.getStatus() != AccountStatus.ACTIVE) {
                throw new TransferRuleException(ACCOUNT_NOT_ACTIVE_CODE, TransferMessages.ACCOUNT_NOT_ACTIVE);
            }

            YearMonth currentMonth = YearMonth.from(createdAt.atZone(BUSINESS_ZONE));
            BigDecimal monthlyExemptAmount = account.getExemptMonth().equals(currentMonth)
                    ? account.getExemptMonthlyAmount() : ZERO;
            boolean exemptAccount = account.isGmfExempt() && account.getType() == AccountType.SAVINGS;
            BigDecimal gmf = calculateGmf(command.getAmount(), monthlyExemptAmount, exemptAccount);

            BigDecimal dailyTotal = repository.findTransfersByAccount(account.getNumber()).stream()
                    .filter(this::countsTowardDailyLimit)
                    .filter(transfer -> transfer.getCreatedAt().atZone(BUSINESS_ZONE).toLocalDate()
                            .equals(createdAt.atZone(BUSINESS_ZONE).toLocalDate()))
                    .map(Transfer::getAmount)
                    .reduce(ZERO, BigDecimal::add);
            if (dailyTotal.add(command.getAmount())
                    .compareTo(TransferConstants.MAX_DAILY_TRANSFER_AMOUNT) > 0) {
                String message = String.format(TransferMessages.DAILY_LIMIT_EXCEEDED,
                        TransferConstants.MAX_DAILY_TRANSFER_AMOUNT.toPlainString());
                throw new TransferRuleException(DAILY_LIMIT_EXCEEDED_CODE, message);
            }

            BigDecimal totalDebit = command.getAmount().add(gmf);
            if (account.availableBalance().compareTo(totalDebit) < 0) {
                throw new TransferRuleException(INSUFFICIENT_BALANCE_CODE,
                        TransferMessages.INSUFFICIENT_BALANCE);
            }

            Transfer transfer = new Transfer(transferId, account.getNumber(), command.getDestinationEntity(),
                    command.getDestinationAccount(), command.getAmount(), gmf,
                    TransferStatus.PENDING, null, createdAt);
            BigDecimal nextMonthlyAmount = exemptAccount
                    ? monthlyExemptAmount.add(command.getAmount()) : monthlyExemptAmount;
            Account updatedAccount = account.afterTransfer(totalDebit, nextMonthlyAmount, currentMonth);
            List<Movement> movements = createMovements(account, transfer, createdAt);
            IdempotencyRecord idempotencyRecord =
                    new IdempotencyRecord(command.getIdempotencyKey(), fingerprint, transfer);

            CommitResult commitResult = repository.commitTransfer(account.getVersion(), updatedAccount,
                    transfer, movements, idempotencyRecord);
            if (commitResult == CommitResult.COMMITTED) {
                return transfer;
            }
            if (commitResult == CommitResult.IDEMPOTENCY_KEY_EXISTS) {
                return repository.findIdempotencyRecord(command.getIdempotencyKey())
                        .map(record -> resolveIdempotency(record, fingerprint))
                        .orElseThrow(() -> new IllegalStateException("Idempotency record disappeared."));
            }
        }
        throw new TransferRuleException("DATOS_INVALIDOS", TransferMessages.CONCURRENT_UPDATE);
    }

    private void validateCommand(CreateTransferCommand command) {
        if (command.getAmount().signum() <= 0 || command.getAmount().stripTrailingZeros().scale() > 0
                || !command.getSourceAccount().matches("[0-9]+")
                || !command.getDestinationEntity().matches("[0-9]+")
                || !command.getDestinationAccount().matches("[0-9]+")) {
            throw new TransferRuleException(INVALID_DATA_CODE, TransferMessages.INVALID_DATA);
        }
    }

    private Transfer resolveIdempotency(IdempotencyRecord record, String fingerprint) {
        if (!record.getBodyFingerprint().equals(fingerprint)) {
            throw new IdempotencyConflictException(TransferMessages.IDEMPOTENCY_CONFLICT);
        }
        return record.getTransfer();
    }

    private BigDecimal calculateGmf(BigDecimal amount, BigDecimal monthlyExemptAmount,
                                    boolean exemptAccount) {
        BigDecimal taxableAmount = amount;
        if (exemptAccount) {
            BigDecimal remainingExemption = TransferConstants.EXEMPT_AMOUNT_LIMIT
                    .subtract(monthlyExemptAmount).max(ZERO);
            taxableAmount = amount.subtract(remainingExemption).max(ZERO);
        }
        return taxableAmount.multiply(TransferConstants.GMF_RATE).setScale(0, RoundingMode.HALF_UP);
    }

    private boolean countsTowardDailyLimit(Transfer transfer) {
        return transfer.getStatus() == TransferStatus.PENDING
                || transfer.getStatus() == TransferStatus.SENT
                || transfer.getStatus() == TransferStatus.ACCEPTED;
    }

    private List<Movement> createMovements(Account account, Transfer transfer, Instant createdAt) {
        List<Movement> movements = new ArrayList<>();
        BigDecimal balanceAfterTransfer = account.getLedgerBalance().subtract(transfer.getAmount());
        movements.add(new Movement("MOV-" + UUID.randomUUID(), account.getNumber(), transfer.getId(),
                MovementType.TRANSFER_DEBIT, transfer.getAmount(), balanceAfterTransfer, createdAt));
        if (transfer.getGmf().signum() > 0) {
            movements.add(new Movement("MOV-" + UUID.randomUUID(), account.getNumber(), transfer.getId(),
                    MovementType.GMF_DEBIT, transfer.getGmf(),
                    balanceAfterTransfer.subtract(transfer.getGmf()), createdAt));
        }
        return List.copyOf(movements);
    }
}
