package ma.enset.bankaccount;

import ma.enset.bankaccount.entities.BankAccount;
import ma.enset.bankaccount.entities.Customer;
import ma.enset.bankaccount.enums.AccountType;
import ma.enset.bankaccount.repositories.BankAccountRepository;
import ma.enset.bankaccount.repositories.CustomerRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Test de la couche DAO (étape 4). */
@DataJpaTest
@ActiveProfiles("test")
class BankAccountRepositoryTest {

    @Autowired BankAccountRepository bankAccountRepository;
    @Autowired CustomerRepository customerRepository;

    private BankAccount account(AccountType type, double balance, Customer customer) {
        return BankAccount.builder()
                .id(UUID.randomUUID().toString())
                .createdAt(Instant.now())
                .balance(balance)
                .currency("MAD")
                .type(type)
                .customer(customer)
                .build();
    }

    @Test
    void savesAndReadsBackAnAccount() {
        BankAccount saved = bankAccountRepository.save(account(AccountType.CURRENT_ACCOUNT, 5000, null));

        assertThat(bankAccountRepository.findById(saved.getId()))
                .get()
                .satisfies(found -> {
                    assertThat(found.getBalance()).isEqualTo(5000);
                    assertThat(found.getCurrency()).isEqualTo("MAD");
                    assertThat(found.getType()).isEqualTo(AccountType.CURRENT_ACCOUNT);
                });
    }

    @Test
    void findsAccountsByType() {
        bankAccountRepository.save(account(AccountType.CURRENT_ACCOUNT, 100, null));
        bankAccountRepository.save(account(AccountType.SAVING_ACCOUNT, 200, null));
        bankAccountRepository.save(account(AccountType.SAVING_ACCOUNT, 300, null));

        assertThat(bankAccountRepository.findByType(AccountType.SAVING_ACCOUNT))
                .hasSize(2)
                .allMatch(a -> a.getType() == AccountType.SAVING_ACCOUNT);
    }

    @Test
    void findsAccountsOfACustomer() {
        Customer salma = customerRepository.save(Customer.builder().name("Salma").build());
        Customer omar = customerRepository.save(Customer.builder().name("Omar").build());
        bankAccountRepository.save(account(AccountType.CURRENT_ACCOUNT, 100, salma));
        bankAccountRepository.save(account(AccountType.SAVING_ACCOUNT, 200, salma));
        bankAccountRepository.save(account(AccountType.SAVING_ACCOUNT, 300, omar));

        assertThat(bankAccountRepository.findByCustomerId(salma.getId())).hasSize(2);
        assertThat(bankAccountRepository.findByCustomerId(omar.getId())).hasSize(1);
    }
}
