package ma.enset.escqrs.commands.dto;

public record CreditAccountRequestDTO(String accountId, double amount, String currency) {
}
