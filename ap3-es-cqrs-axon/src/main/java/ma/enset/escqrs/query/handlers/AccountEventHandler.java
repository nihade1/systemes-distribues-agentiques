package ma.enset.escqrs.query.handlers;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ma.enset.escqrs.enums.OperationType;
import ma.enset.escqrs.events.AccountActivatedEvent;
import ma.enset.escqrs.events.AccountCreatedEvent;
import ma.enset.escqrs.events.AccountCreditedEvent;
import ma.enset.escqrs.events.AccountDebitedEvent;
import ma.enset.escqrs.events.AccountStatusUpdatedEvent;
import ma.enset.escqrs.query.dto.AccountOperationDTO;
import ma.enset.escqrs.query.entities.Account;
import ma.enset.escqrs.query.entities.AccountOperation;
import ma.enset.escqrs.query.queries.WatchEventQuery;
import ma.enset.escqrs.query.repositories.AccountOperationRepository;
import ma.enset.escqrs.query.repositories.AccountRepository;
import org.axonframework.config.ProcessingGroup;
import org.axonframework.eventhandling.EventHandler;
import org.axonframework.eventhandling.Timestamp;
import org.axonframework.queryhandling.QueryUpdateEmitter;
import org.springframework.stereotype.Component;

import java.time.Instant;

/**
 * Projection : écoute les événements de l'Event Store et met à jour la base de lecture.
 * Chaque opération est aussi poussée aux abonnés (SSE) via le QueryUpdateEmitter.
 */
@Component
@ProcessingGroup("account-projection")
@RequiredArgsConstructor
@Slf4j
public class AccountEventHandler {

    private final AccountRepository accountRepository;
    private final AccountOperationRepository operationRepository;
    private final QueryUpdateEmitter queryUpdateEmitter;

    @EventHandler
    public void on(AccountCreatedEvent event, @Timestamp Instant timestamp) {
        log.info("Projection de AccountCreatedEvent : {}", event);
        accountRepository.save(Account.builder()
                .id(event.accountId())
                .balance(event.initialBalance())
                .currency(event.currency())
                .status(event.status())
                .createdAt(timestamp)
                .build());
    }

    @EventHandler
    public void on(AccountActivatedEvent event) {
        log.info("Projection de AccountActivatedEvent : {}", event);
        Account account = load(event.accountId());
        account.setStatus(event.status());
        accountRepository.save(account);
    }

    @EventHandler
    public void on(AccountStatusUpdatedEvent event) {
        log.info("Projection de AccountStatusUpdatedEvent : {}", event);
        Account account = load(event.accountId());
        account.setStatus(event.status());
        accountRepository.save(account);
    }

    @EventHandler
    public void on(AccountCreditedEvent event, @Timestamp Instant timestamp) {
        log.info("Projection de AccountCreditedEvent : {}", event);
        recordOperation(event.accountId(), event.amount(), event.currency(), OperationType.CREDIT, timestamp);
    }

    @EventHandler
    public void on(AccountDebitedEvent event, @Timestamp Instant timestamp) {
        log.info("Projection de AccountDebitedEvent : {}", event);
        recordOperation(event.accountId(), event.amount(), event.currency(), OperationType.DEBIT, timestamp);
    }

    private void recordOperation(String accountId, double amount, String currency, OperationType type, Instant timestamp) {
        Account account = load(accountId);
        account.setBalance(account.getBalance() + (type == OperationType.CREDIT ? amount : -amount));
        accountRepository.save(account);

        AccountOperation operation = operationRepository.save(AccountOperation.builder()
                .account(account)
                .amount(amount)
                .currency(currency)
                .type(type)
                .date(timestamp)
                .build());

        // Temps réel : notifie les abonnés qui suivent ce compte
        queryUpdateEmitter.emit(WatchEventQuery.class,
                query -> query.accountId().equals(accountId),
                AccountOperationDTO.from(operation));
    }

    private Account load(String accountId) {
        return accountRepository.findById(accountId)
                .orElseThrow(() -> new IllegalStateException("Compte absent de la base de lecture : " + accountId));
    }
}
