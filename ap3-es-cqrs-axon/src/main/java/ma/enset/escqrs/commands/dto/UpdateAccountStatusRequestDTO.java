package ma.enset.escqrs.commands.dto;

import ma.enset.escqrs.enums.AccountStatus;

public record UpdateAccountStatusRequestDTO(String accountId, AccountStatus status) {
}
