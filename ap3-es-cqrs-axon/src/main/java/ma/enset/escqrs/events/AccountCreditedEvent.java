package ma.enset.escqrs.events;

public record AccountCreditedEvent(String accountId, double amount, String currency) {
}
