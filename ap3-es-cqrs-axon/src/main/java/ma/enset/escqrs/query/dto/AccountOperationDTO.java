package ma.enset.escqrs.query.dto;

import ma.enset.escqrs.enums.OperationType;
import ma.enset.escqrs.query.entities.AccountOperation;

import java.time.Instant;

public record AccountOperationDTO(Long id, String accountId, Instant date, double amount, OperationType type, String currency) {

    public static AccountOperationDTO from(AccountOperation operation) {
        return new AccountOperationDTO(operation.getId(), operation.getAccount().getId(), operation.getDate(),
                operation.getAmount(), operation.getType(), operation.getCurrency());
    }
}
