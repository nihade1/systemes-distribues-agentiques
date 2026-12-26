package ma.enset.escqrs.events;

import ma.enset.escqrs.enums.AccountStatus;

public record AccountActivatedEvent(String accountId, AccountStatus status) {
}
