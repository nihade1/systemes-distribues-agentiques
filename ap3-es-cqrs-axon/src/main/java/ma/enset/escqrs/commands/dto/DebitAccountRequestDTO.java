package ma.enset.escqrs.commands.dto;

public record DebitAccountRequestDTO(String accountId, double amount, String currency) {
}
