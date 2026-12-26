package ma.enset.bankaccount;

import lombok.RequiredArgsConstructor;
import ma.enset.bankaccount.entities.BankAccount;
import ma.enset.bankaccount.entities.Customer;
import ma.enset.bankaccount.enums.AccountType;
import ma.enset.bankaccount.repositories.BankAccountRepository;
import ma.enset.bankaccount.repositories.CustomerRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.UUID;
import java.util.stream.Stream;

/**
 * Jeu de données de démonstration chargé au démarrage (désactivé pendant les tests).
 */
@Component
@Profile("!test")
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final BankAccountRepository bankAccountRepository;
    private final CustomerRepository customerRepository;

    @Override
    public void run(String... args) {
        Stream.of("Salma", "Youssef", "Omar", "Imane").forEach(name -> {
            Customer customer = customerRepository.save(Customer.builder().name(name).build());
            for (int i = 0; i < 5; i++) {
                bankAccountRepository.save(BankAccount.builder()
                        .id(UUID.randomUUID().toString())
                        .type(Math.random() > 0.5 ? AccountType.CURRENT_ACCOUNT : AccountType.SAVING_ACCOUNT)
                        .balance(10_000 + Math.random() * 90_000)
                        .createdAt(Instant.now())
                        .currency("MAD")
                        .customer(customer)
                        .build());
            }
        });
    }
}
