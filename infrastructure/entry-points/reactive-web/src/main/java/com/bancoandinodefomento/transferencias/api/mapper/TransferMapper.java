package com.bancoandinodefomento.transferencias.api.mapper;

import com.bancoandinodefomento.transferencias.api.dto.MovementResponse;
import com.bancoandinodefomento.transferencias.api.dto.MovementStatementResponse;
import com.bancoandinodefomento.transferencias.api.dto.TransferCreatedResponse;
import com.bancoandinodefomento.transferencias.api.dto.TransferDetailsResponse;
import com.bancoandinodefomento.transferencias.model.Movement;
import com.bancoandinodefomento.transferencias.model.MovementPage;
import com.bancoandinodefomento.transferencias.model.Transfer;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.math.BigDecimal;
import java.util.List;

@Mapper(componentModel = "spring")
public interface TransferMapper {
    @Mapping(target = "estado", expression = "java(transfer.getStatus().apiValue())")
    @Mapping(target = "monto", expression = "java(toMoney(transfer.getAmount()))")
    @Mapping(target = "gmf", expression = "java(toMoney(transfer.getGmf()))")
    TransferCreatedResponse toCreatedResponse(Transfer transfer);

    @Mapping(target = "sourceAccount", source = "sourceAccount")
    @Mapping(target = "destinationEntity", source = "destinationEntity")
    @Mapping(target = "destinationAccount", source = "destinationAccount")
    @Mapping(target = "amount", expression = "java(toMoney(transfer.getAmount()))")
    @Mapping(target = "gmf", expression = "java(toMoney(transfer.getGmf()))")
    @Mapping(target = "status", expression = "java(transfer.getStatus().apiValue())")
    @Mapping(target = "ripiReference", source = "ripiReference")
    @Mapping(target = "createdAt", source = "createdAt")
    TransferDetailsResponse toDetailsResponse(Transfer transfer);

    @Mapping(target = "accountNumber", source = "accountNumber")
    @Mapping(target = "transferId", source = "transferId")
    @Mapping(target = "type", expression = "java(movement.getType().apiValue())")
    @Mapping(target = "value", expression = "java(toMoney(movement.getValue()))")
    @Mapping(target = "resultingBalance",
            expression = "java(toMoney(movement.getResultingLedgerBalance()))")
    @Mapping(target = "occurredAt", source = "occurredAt")
    MovementResponse toMovementResponse(Movement movement);

    List<MovementResponse> toMovementResponses(List<Movement> movements);

    default MovementStatementResponse toStatementResponse(MovementPage page) {
        return new MovementStatementResponse(toMovementResponses(page.getMovements()),
                page.getNextCursor());
    }

    default String toMoney(BigDecimal amount) {
        return amount.setScale(2).toPlainString();
    }
}
