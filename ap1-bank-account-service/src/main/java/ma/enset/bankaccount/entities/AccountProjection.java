package ma.enset.bankaccount.entities;

import ma.enset.bankaccount.enums.AccountType;
import org.springframework.data.rest.core.config.Projection;

/**
 * Projection Spring Data REST : GET /bankAccounts?projection=p1
 */
@Projection(types = BankAccount.class, name = "p1")
public interface AccountProjection {
    String getId();
    AccountType getType();
    Double getBalance();
}
