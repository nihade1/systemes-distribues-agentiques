package ma.enset.ebank.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ma.enset.ebank.enums.AccountType;
import ma.enset.ebank.feign.CustomerRestClient;
import ma.enset.ebank.model.Customer;
import ma.enset.ebank.repository.BankAccountRepository;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.annotation.Profile;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Crée des comptes de démonstration au démarrage (un compte courant et un compte épargne par client).
 * customer-service pouvant ne pas être encore enregistré dans l'annuaire, on réessaie sans bloquer le démarrage.
 */
@Component
@Profile("!test")
@RequiredArgsConstructor
@Slf4j
public class SampleAccountsInitializer {

    private final EBankService eBankService;
    private final BankAccountRepository accountRepository;
    private final CustomerRestClient customerRestClient;

    @Async
    @EventListener(ApplicationReadyEvent.class)
    public void generate() throws InterruptedException {
        for (int attempt = 1; attempt <= 12; attempt++) {
            if (accountRepository.count() > 0) return;
            List<Customer> customers = customerRestClient.getAllCustomers();
            if (!customers.isEmpty()) {
                int rank = 1;
                for (Customer customer : customers) {
                    eBankService.openAccount(customer.id(), 10_000.0 * rank, "MAD", AccountType.CURRENT_ACCOUNT);
                    eBankService.openAccount(customer.id(), 25_000.0 * rank, "MAD", AccountType.SAVING_ACCOUNT);
                    rank++;
                }
                log.info("{} comptes de demonstration crees", accountRepository.count());
                return;
            }
            log.warn("customer-service pas encore disponible (essai {}/12)", attempt);
            Thread.sleep(10_000);
        }
    }
}
