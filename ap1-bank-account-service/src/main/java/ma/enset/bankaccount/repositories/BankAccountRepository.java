package ma.enset.bankaccount.repositories;

import ma.enset.bankaccount.entities.BankAccount;
import ma.enset.bankaccount.enums.AccountType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.data.rest.core.annotation.RepositoryRestResource;
import org.springframework.data.rest.core.annotation.RestResource;

import java.util.List;

@RepositoryRestResource
public interface BankAccountRepository extends JpaRepository<BankAccount, String> {

    // GET /bankAccounts/search/byType?t=CURRENT_ACCOUNT
    @RestResource(path = "byType")
    List<BankAccount> findByType(@Param("t") AccountType type);

    List<BankAccount> findByCustomerId(@Param("customerId") Long customerId);
}
