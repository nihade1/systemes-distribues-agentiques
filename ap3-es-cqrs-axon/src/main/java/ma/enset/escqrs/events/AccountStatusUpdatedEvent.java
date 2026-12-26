package ma.enset.escqrs.events;

import ma.enset.escqrs.enums.AccountStatus;

public record AccountStatusUpdatedEvent(String accountId, AccountStatus status) {
}
