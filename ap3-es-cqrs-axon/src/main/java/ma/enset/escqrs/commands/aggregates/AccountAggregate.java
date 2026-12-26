package ma.enset.escqrs.commands.aggregates;

import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ma.enset.escqrs.commands.commands.AddAccountCommand;
import ma.enset.escqrs.commands.commands.CreditAccountCommand;
import ma.enset.escqrs.commands.commands.DebitAccountCommand;
import ma.enset.escqrs.commands.commands.UpdateAccountStatusCommand;
import ma.enset.escqrs.enums.AccountStatus;
import ma.enset.escqrs.events.AccountActivatedEvent;
import ma.enset.escqrs.events.AccountCreatedEvent;
import ma.enset.escqrs.events.AccountCreditedEvent;
import ma.enset.escqrs.events.AccountDebitedEvent;
import ma.enset.escqrs.events.AccountStatusUpdatedEvent;
import ma.enset.escqrs.exceptions.BusinessRuleException;
import org.axonframework.commandhandling.CommandHandler;
import org.axonframework.eventsourcing.EventSourcingHandler;
import org.axonframework.modelling.command.AggregateIdentifier;
import org.axonframework.modelling.command.AggregateLifecycle;
import org.axonframework.spring.stereotype.Aggregate;

/**
 * Agrégat « compte bancaire ».
 * <ul>
 *   <li>Fonction de décision : les {@code @CommandHandler} vérifient les règles métier puis émettent des événements.</li>
 *   <li>Fonction d'évolution : les {@code @EventSourcingHandler} mutent l'état à partir des événements
 *       (à l'émission, puis à chaque rechargement de l'agrégat depuis l'Event Store).</li>
 * </ul>
 */
@Aggregate
@NoArgsConstructor // requis par Axon pour reconstruire l'agrégat à partir de ses événements
@Slf4j
public class AccountAggregate {

    @AggregateIdentifier
    private String accountId;
    private double balance;
    private String currency;
    private AccountStatus status;

    // ------------------------------------------------------------------ décisions

    @CommandHandler
    public AccountAggregate(AddAccountCommand command) {
        log.info("Commande AddAccountCommand : {}", command);
        if (command.initialBalance() < 0) {
            throw new BusinessRuleException("Le solde initial ne peut pas être négatif");
        }
        if (command.currency() == null || command.currency().isBlank()) {
            throw new BusinessRuleException("La devise est obligatoire");
        }
        AggregateLifecycle.apply(new AccountCreatedEvent(
                command.id(), command.initialBalance(), command.currency(), AccountStatus.CREATED));
        AggregateLifecycle.apply(new AccountActivatedEvent(command.id(), AccountStatus.ACTIVATED));
    }

    @CommandHandler
    public void handle(CreditAccountCommand command) {
        log.info("Commande CreditAccountCommand : {}", command);
        requireActivated();
        requirePositive(command.amount());
        requireSameCurrency(command.currency());
        AggregateLifecycle.apply(new AccountCreditedEvent(command.id(), command.amount(), currency));
    }

    @CommandHandler
    public void handle(DebitAccountCommand command) {
        log.info("Commande DebitAccountCommand : {}", command);
        requireActivated();
        requirePositive(command.amount());
        requireSameCurrency(command.currency());
        if (command.amount() > balance) {
            throw new BusinessRuleException("Solde insuffisant : " + balance + " " + currency);
        }
        AggregateLifecycle.apply(new AccountDebitedEvent(command.id(), command.amount(), currency));
    }

    @CommandHandler
    public void handle(UpdateAccountStatusCommand command) {
        log.info("Commande UpdateAccountStatusCommand : {}", command);
        if (command.status() == null) {
            throw new BusinessRuleException("Le nouveau statut est obligatoire");
        }
        if (command.status() == status) {
            throw new BusinessRuleException("Le compte est déjà à l'état " + status);
        }
        AggregateLifecycle.apply(new AccountStatusUpdatedEvent(command.id(), command.status()));
    }

    // ------------------------------------------------------------------ évolution

    @EventSourcingHandler
    public void on(AccountCreatedEvent event) {
        this.accountId = event.accountId();
        this.balance = event.initialBalance();
        this.currency = event.currency();
        this.status = event.status();
    }

    @EventSourcingHandler
    public void on(AccountActivatedEvent event) {
        this.status = event.status();
    }

    @EventSourcingHandler
    public void on(AccountCreditedEvent event) {
        this.balance += event.amount();
    }

    @EventSourcingHandler
    public void on(AccountDebitedEvent event) {
        this.balance -= event.amount();
    }

    @EventSourcingHandler
    public void on(AccountStatusUpdatedEvent event) {
        this.status = event.status();
    }

    // ------------------------------------------------------------------ règles métier

    private void requireActivated() {
        if (status != AccountStatus.ACTIVATED) {
            throw new BusinessRuleException("Le compte n'est pas activé (état actuel : " + status + ")");
        }
    }

    private void requirePositive(double amount) {
        if (amount <= 0) {
            throw new BusinessRuleException("Le montant doit être strictement positif");
        }
    }

    private void requireSameCurrency(String requestedCurrency) {
        if (requestedCurrency != null && !requestedCurrency.isBlank() && !requestedCurrency.equalsIgnoreCase(currency)) {
            throw new BusinessRuleException("Devise " + requestedCurrency + " différente de celle du compte (" + currency + ")");
        }
    }
}
