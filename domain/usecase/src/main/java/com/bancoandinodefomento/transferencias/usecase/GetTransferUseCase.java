package com.bancoandinodefomento.transferencias.usecase;

import com.bancoandinodefomento.transferencias.model.Transfer;
import com.bancoandinodefomento.transferencias.model.gateways.TransferRepository;
import reactor.core.publisher.Mono;

import java.util.Optional;

public final class GetTransferUseCase {
    private final TransferRepository repository;

    public GetTransferUseCase(TransferRepository repository) {
        this.repository = repository;
    }

    public Mono<Optional<Transfer>> execute(String transferId, String customerDocument) {
        return Mono.fromSupplier(() -> repository.findTransferById(transferId)
                .filter(transfer -> repository.findAccountByNumber(transfer.getSourceAccount())
                        .map(account -> account.getHolderDocument().equals(customerDocument))
                        .orElse(false)));
    }
}
