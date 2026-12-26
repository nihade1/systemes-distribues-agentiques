package ma.enset.escqrs;

import ma.enset.escqrs.commands.aggregates.AccountAggregate;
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
import org.axonframework.test.aggregate.AggregateTestFixture;
import org.axonframework.test.aggregate.FixtureConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Tests de l'agrégat au format « étant donné ces événements / quand cette commande / alors ces événements ».
 */
class AccountAggregateTest {

    private static final String ID = "compte-1";

    private FixtureConfiguration<AccountAggregate> fixture;

    @BeforeEach
    void setUp() {
        fixture = new AggregateTestFixture<>(AccountAggregate.class);
    }

    private static Object[] activeAccountWith(double balance) {
        return new Object[]{
                new AccountCreatedEvent(ID, balance, "MAD", AccountStatus.CREATED),
                new AccountActivatedEvent(ID, AccountStatus.ACTIVATED)};
    }

    @Test
    void creatingAnAccountEmitsCreatedThenActivated() {
        fixture.givenNoPriorActivity()
                .when(new AddAccountCommand(ID, 1000, "MAD"))
                .expectSuccessfulHandlerExecution()
                .expectEvents(
                        new AccountCreatedEvent(ID, 1000, "MAD", AccountStatus.CREATED),
                        new AccountActivatedEvent(ID, AccountStatus.ACTIVATED));
    }

    @Test
    void refusesNegativeInitialBalance() {
        fixture.givenNoPriorActivity()
                .when(new AddAccountCommand(ID, -1, "MAD"))
                .expectException(BusinessRuleException.class)
                .expectExceptionMessage("Le solde initial ne peut pas être négatif")
                .expectNoEvents();
    }

    @Test
    void refusesAccountWithoutCurrency() {
        fixture.givenNoPriorActivity()
                .when(new AddAccountCommand(ID, 100, " "))
                .expectException(BusinessRuleException.class)
                .expectNoEvents();
    }

    @Test
    void creditsAnActivatedAccount() {
        fixture.given(activeAccountWith(1000))
                .when(new CreditAccountCommand(ID, 250, "MAD"))
                .expectEvents(new AccountCreditedEvent(ID, 250, "MAD"));
    }

    @Test
    void refusesZeroOrNegativeAmounts() {
        fixture.given(activeAccountWith(1000))
                .when(new CreditAccountCommand(ID, 0, "MAD"))
                .expectException(BusinessRuleException.class)
                .expectExceptionMessage("Le montant doit être strictement positif")
                .expectNoEvents();
        fixture.given(activeAccountWith(1000))
                .when(new DebitAccountCommand(ID, -5, "MAD"))
                .expectException(BusinessRuleException.class)
                .expectNoEvents();
    }

    @Test
    void debitsWhenBalanceIsSufficient() {
        fixture.given(activeAccountWith(1000))
                .andGiven(new AccountCreditedEvent(ID, 500, "MAD"))
                .when(new DebitAccountCommand(ID, 1500, "MAD"))
                .expectEvents(new AccountDebitedEvent(ID, 1500, "MAD"));
    }

    @Test
    void refusesDebitGreaterThanBalance() {
        fixture.given(activeAccountWith(1000))
                .andGiven(new AccountDebitedEvent(ID, 900, "MAD"))
                .when(new DebitAccountCommand(ID, 200, "MAD"))
                .expectException(BusinessRuleException.class)
                .expectExceptionMessage("Solde insuffisant : 100.0 MAD")
                .expectNoEvents();
    }

    @Test
    void refusesOperationsInAnotherCurrency() {
        fixture.given(activeAccountWith(1000))
                .when(new CreditAccountCommand(ID, 50, "EUR"))
                .expectException(BusinessRuleException.class)
                .expectNoEvents();
    }

    @Test
    void refusesOperationsOnASuspendedAccount() {
        fixture.given(activeAccountWith(1000))
                .andGiven(new AccountStatusUpdatedEvent(ID, AccountStatus.SUSPENDED))
                .when(new CreditAccountCommand(ID, 50, "MAD"))
                .expectException(BusinessRuleException.class)
                .expectExceptionMessage("Le compte n'est pas activé (état actuel : SUSPENDED)")
                .expectNoEvents();
    }

    @Test
    void updatesStatusOnlyWhenItChanges() {
        fixture.given(activeAccountWith(1000))
                .when(new UpdateAccountStatusCommand(ID, AccountStatus.BLOCKED))
                .expectEvents(new AccountStatusUpdatedEvent(ID, AccountStatus.BLOCKED));
        fixture.given(activeAccountWith(1000))
                .when(new UpdateAccountStatusCommand(ID, AccountStatus.ACTIVATED))
                .expectException(BusinessRuleException.class)
                .expectExceptionMessage("Le compte est déjà à l'état ACTIVATED")
                .expectNoEvents();
    }

    @Test
    void reactivatedAccountAcceptsOperationsAgain() {
        fixture.given(activeAccountWith(1000))
                .andGiven(new AccountStatusUpdatedEvent(ID, AccountStatus.SUSPENDED))
                .andGiven(new AccountStatusUpdatedEvent(ID, AccountStatus.ACTIVATED))
                .when(new DebitAccountCommand(ID, 1000, null))
                .expectEvents(new AccountDebitedEvent(ID, 1000, "MAD"));
    }
}
