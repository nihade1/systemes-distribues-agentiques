package ma.enset.escqrs.events;

import ma.enset.escqrs.enums.AccountStatus;

public record AccountCreatedEvent(String accountId, double initialBalance, String currency, AccountStatus status) {
}
