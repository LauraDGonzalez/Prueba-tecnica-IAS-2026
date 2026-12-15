package com.bancoandinodefomento.transferencias.usecase;

import com.bancoandinodefomento.transferencias.model.Account;
import com.bancoandinodefomento.transferencias.model.Movement;
import com.bancoandinodefomento.transferencias.model.MovementPage;
import com.bancoandinodefomento.transferencias.model.gateways.TransferRepository;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Base64;
import java.util.Comparator;
import java.util.List;

import static com.bancoandinodefomento.transferencias.usecase.TransferConstants.BUSINESS_ZONE;

public final class GetMovementStatementUseCase {
    private final TransferRepository repository;

    public GetMovementStatementUseCase(TransferRepository repository) {
        this.repository = repository;
    }

    public Mono<MovementPage> execute(String accountNumber, String customerDocument, LocalDate from,
                                      LocalDate to, int limit, String cursor) {
        return Mono.fromSupplier(() -> createPage(accountNumber, customerDocument, from, to, limit, cursor));
    }

    private MovementPage createPage(String accountNumber, String customerDocument, LocalDate from,
                                    LocalDate to, int limit, String cursor) {
        if (from == null || to == null || from.isAfter(to)
                || limit < TransferConstants.MIN_PAGE_SIZE || limit > TransferConstants.MAX_PAGE_SIZE) {
            throw new TransferRuleException("DATOS_INVALIDOS", TransferMessages.INVALID_DATA);
        }
        Account account = repository.findAccountByNumber(accountNumber)
                .filter(found -> found.getHolderDocument().equals(customerDocument))
                .orElseThrow(() -> new ResourceNotFoundException(TransferMessages.ACCOUNT_NOT_FOUND));

        CursorPosition position = cursor == null || cursor.isBlank() ? null : decodeCursor(cursor);
        Comparator<Movement> order = Comparator.comparing(Movement::getOccurredAt)
                .thenComparing(Movement::getId).reversed();
        List<Movement> filtered = repository.findMovementsByAccount(account.getNumber()).stream()
                .filter(movement -> {
                    LocalDate movementDate = movement.getOccurredAt().atZone(BUSINESS_ZONE).toLocalDate();
                    return !movementDate.isBefore(from) && !movementDate.isAfter(to);
                })
                .filter(movement -> position == null || isAfterCursor(movement, position))
                .sorted(order)
                .toList();

        boolean hasNext = filtered.size() > limit;
        List<Movement> pageItems = filtered.stream().limit(limit).toList();
        String nextCursor = hasNext ? encodeCursor(pageItems.get(pageItems.size() - 1)) : null;
        return new MovementPage(pageItems, nextCursor);
    }

    private boolean isAfterCursor(Movement movement, CursorPosition cursor) {
        int timestampComparison = movement.getOccurredAt().compareTo(cursor.occurredAt());
        return timestampComparison < 0
                || timestampComparison == 0 && movement.getId().compareTo(cursor.id()) < 0;
    }

    private String encodeCursor(Movement movement) {
        String value = movement.getOccurredAt() + "|" + movement.getId();
        return Base64.getUrlEncoder().withoutPadding()
                .encodeToString(value.getBytes(StandardCharsets.UTF_8));
    }

    private CursorPosition decodeCursor(String cursor) {
        try {
            String decoded = new String(Base64.getUrlDecoder().decode(cursor), StandardCharsets.UTF_8);
            String[] parts = decoded.split("\\|", 2);
            if (parts.length != 2 || parts[1].isBlank()) {
                throw new IllegalArgumentException();
            }
            return new CursorPosition(Instant.parse(parts[0]), parts[1]);
        } catch (IllegalArgumentException | DateTimeParseException exception) {
            throw new TransferRuleException("DATOS_INVALIDOS", TransferMessages.INVALID_DATA);
        }
    }

    private record CursorPosition(Instant occurredAt, String id) {
    }
}
