package com.bancoandinodefomento.transferencias.api;

import com.bancoandinodefomento.transferencias.api.dto.ApiErrorResponse;
import com.bancoandinodefomento.transferencias.api.dto.CreateTransferRequest;
import com.bancoandinodefomento.transferencias.api.mapper.TransferMapper;
import com.bancoandinodefomento.transferencias.model.CreateTransferCommand;
import com.bancoandinodefomento.transferencias.model.Transfer;
import com.bancoandinodefomento.transferencias.usecase.CreateTransferUseCase;
import com.bancoandinodefomento.transferencias.usecase.GetMovementStatementUseCase;
import com.bancoandinodefomento.transferencias.usecase.GetTransferUseCase;
import com.bancoandinodefomento.transferencias.usecase.ResourceNotFoundException;
import com.bancoandinodefomento.transferencias.usecase.TransferConstants;
import com.bancoandinodefomento.transferencias.usecase.TransferMessages;
import com.bancoandinodefomento.transferencias.usecase.TransferRuleException;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.server.ServerRequest;
import org.springframework.web.reactive.function.server.ServerResponse;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.net.URI;
import java.security.Principal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Set;
import java.util.UUID;

@Component
public class Handler {
    private static final String INVALID_DATA_CODE = "DATOS_INVALIDOS";
    private static final String NOT_FOUND_CODE = "NO_ENCONTRADO";
    private static final String IDEMPOTENCY_HEADER = "Idempotency-Key";

    private final CreateTransferUseCase createTransferUseCase;
    private final GetTransferUseCase getTransferUseCase;
    private final GetMovementStatementUseCase getMovementStatementUseCase;
    private final TransferMapper transferMapper;
    private final Validator validator;

    public Handler(CreateTransferUseCase createTransferUseCase, GetTransferUseCase getTransferUseCase,
                   GetMovementStatementUseCase getMovementStatementUseCase,
                   TransferMapper transferMapper, Validator validator) {
        this.createTransferUseCase = createTransferUseCase;
        this.getTransferUseCase = getTransferUseCase;
        this.getMovementStatementUseCase = getMovementStatementUseCase;
        this.transferMapper = transferMapper;
        this.validator = validator;
    }

    public Mono<ServerResponse> createTransfer(ServerRequest request) {
        String key = request.headers().firstHeader(IDEMPOTENCY_HEADER);
        if (key == null) {
            return Mono.error(invalidData());
        }
        String normalizedKey;
        try {
            UUID idempotencyKey = UUID.fromString(key);
            if (!idempotencyKey.toString().equalsIgnoreCase(key)) {
                return Mono.error(invalidData());
            }
            normalizedKey = idempotencyKey.toString();
        } catch (IllegalArgumentException exception) {
            return Mono.error(invalidData());
        }

        return request.bodyToMono(CreateTransferRequest.class)
                .switchIfEmpty(Mono.error(invalidData()))
                .flatMap(body -> validate(body)
                        .then(currentSubject(request))
                        .flatMap(subject -> createTransferUseCase.execute(
                                new CreateTransferCommand(normalizedKey, body.getSourceAccount(),
                                        body.getDestinationEntity(), body.getDestinationAccount(),
                                        new BigDecimal(body.getAmount())), subject)))
                .flatMap(transfer -> ServerResponse.created(URI.create("/transferencias/" + transfer.getId()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .bodyValue(transferMapper.toCreatedResponse(transfer)));
    }

    public Mono<ServerResponse> getTransfer(ServerRequest request) {
        return currentSubject(request)
                .flatMap(subject -> getTransferUseCase.execute(request.pathVariable("id"), subject))
                .flatMap(transfer -> transfer
                        .map(value -> ServerResponse.ok().contentType(MediaType.APPLICATION_JSON)
                                .bodyValue(transferMapper.toDetailsResponse(value)))
                        .orElseGet(() -> ServerResponse.notFound().build()));
    }

    public Mono<ServerResponse> getMovements(ServerRequest request) {
        return Mono.defer(() -> {
            String accountNumber = request.pathVariable("numero");
            LocalDate from = parseDate(request.queryParam("desde").orElse(null));
            LocalDate to = parseDate(request.queryParam("hasta").orElse(null));
            int limit = parseLimit(request.queryParam("limite").orElse(null));
            String cursor = request.queryParam("cursor").orElse(null);

            return currentSubject(request)
                    .flatMap(subject -> getMovementStatementUseCase.execute(accountNumber, subject,
                            from, to, limit, cursor))
                    .flatMap(page -> ServerResponse.ok().contentType(MediaType.APPLICATION_JSON)
                            .bodyValue(transferMapper.toStatementResponse(page)));
        });
    }

    Mono<ServerResponse> error(HttpStatus status, String code, String message) {
        return ServerResponse.status(status).contentType(MediaType.APPLICATION_JSON)
                .bodyValue(new ApiErrorResponse(code, message));
    }

    Mono<ServerResponse> invalidDataResponse() {
        return error(HttpStatus.UNPROCESSABLE_ENTITY, INVALID_DATA_CODE, TransferMessages.INVALID_DATA);
    }

    Mono<ServerResponse> ruleErrorResponse(TransferRuleException exception) {
        return error(HttpStatus.UNPROCESSABLE_ENTITY, exception.getCode(), exception.getMessage());
    }

    Mono<ServerResponse> resourceNotFoundResponse(ResourceNotFoundException exception) {
        return error(HttpStatus.NOT_FOUND, NOT_FOUND_CODE, exception.getMessage());
    }

    private Mono<Void> validate(CreateTransferRequest body) {
        Set<ConstraintViolation<CreateTransferRequest>> violations = validator.validate(body);
        return violations.isEmpty() ? Mono.empty() : Mono.error(invalidData());
    }

    private Mono<String> currentSubject(ServerRequest request) {
        return request.principal().map(Principal::getName)
                .switchIfEmpty(Mono.error(invalidData()));
    }

    private LocalDate parseDate(String value) {
        if (value == null) {
            throw invalidData();
        }
        try {
            return LocalDate.parse(value);
        } catch (DateTimeParseException exception) {
            throw invalidData();
        }
    }

    private int parseLimit(String value) {
        if (value == null) {
            return TransferConstants.DEFAULT_PAGE_SIZE;
        }
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException exception) {
            throw invalidData();
        }
    }

    private TransferRuleException invalidData() {
        return new TransferRuleException(INVALID_DATA_CODE, TransferMessages.INVALID_DATA);
    }
}
