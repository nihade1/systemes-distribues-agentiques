package ma.enset.escqrs.commands.dto;

public record AddNewAccountRequestDTO(double initialBalance, String currency) {
}
