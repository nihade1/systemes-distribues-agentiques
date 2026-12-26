package ma.enset.bankaccount.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ma.enset.bankaccount.enums.AccountType;

import java.time.Instant;

@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class BankAccountResponseDTO {
    private String id;
    private Instant createdAt;
    private Double balance;
    private String currency;
    private AccountType type;
}
