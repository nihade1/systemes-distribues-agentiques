package ma.enset.escqrs.query.dto;

import ma.enset.escqrs.enums.AccountStatus;
import ma.enset.escqrs.query.entities.Account;

import java.time.Instant;

public record AccountDTO(String id, double balance, Instant createdAt, AccountStatus status, String currency) {

    public static AccountDTO from(Account account) {
        return new AccountDTO(account.getId(), account.getBalance(), account.getCreatedAt(),
                account.getStatus(), account.getCurrency());
    }
}
