package com.bancoandinodefomento.transferencias.model.gateways;

import com.bancoandinodefomento.transferencias.model.Account;
import com.bancoandinodefomento.transferencias.model.CommitResult;
import com.bancoandinodefomento.transferencias.model.IdempotencyRecord;
import com.bancoandinodefomento.transferencias.model.Movement;
import com.bancoandinodefomento.transferencias.model.Transfer;

import java.util.List;
import java.util.Optional;

public interface TransferRepository {
    Optional<Account> findAccountByNumber(String accountNumber);

    List<Transfer> findTransfersByAccount(String accountNumber);

    Optional<Transfer> findTransferById(String transferId);

    List<Movement> findMovementsByAccount(String accountNumber);

    Optional<IdempotencyRecord> findIdempotencyRecord(String key);

    CommitResult commitTransfer(long expectedAccountVersion, Account updatedAccount,
                                Transfer transfer, List<Movement> movements,
                                IdempotencyRecord idempotencyRecord);
}
