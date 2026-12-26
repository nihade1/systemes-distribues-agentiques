package ma.enset.escqrs.events;

public record AccountDebitedEvent(String accountId, double amount, String currency) {
}
