package ma.enset.ebank.service;

import lombok.RequiredArgsConstructor;
import ma.enset.ebank.entities.AccountOperation;
import ma.enset.ebank.entities.BankAccount;
import ma.enset.ebank.enums.AccountType;
import ma.enset.ebank.enums.OperationType;
import ma.enset.ebank.exceptions.AccountNotFoundException;
import ma.enset.ebank.exceptions.BusinessRuleException;
import ma.enset.ebank.exceptions.CustomerServiceUnavailableException;
import ma.enset.ebank.feign.CustomerRestClient;
import ma.enset.ebank.model.Customer;
import ma.enset.ebank.repository.AccountOperationRepository;
import ma.enset.ebank.repository.BankAccountRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Logique métier de la banque. Un compte ne stocke que l'identifiant de son client ;
 * le détail du client est récupéré auprès de customer-service via OpenFeign.
 */
@Service
@Transactional
@RequiredArgsConstructor
public class EBankService {

    private final BankAccountRepository accountRepository;
    private final AccountOperationRepository operationRepository;
    private final CustomerRestClient customerRestClient;

    // ------------------------------------------------------------------ consultation

    @Transactional(readOnly = true)
    public List<BankAccount> listAccounts(Long customerId) {
        List<BankAccount> accounts = customerId == null
                ? accountRepository.findAll()
                : accountRepository.findByCustomerId(customerId);
        // Un seul appel à customer-service par client, même s'il possède plusieurs comptes
        Map<Long, Customer> customers = new HashMap<>();
        accounts.forEach(account -> account.setCustomer(
                customers.computeIfAbsent(account.getCustomerId(), customerRestClient::getCustomerById)));
        return accounts;
    }

    @Transactional(readOnly = true)
    public BankAccount getAccount(String accountId) {
        BankAccount account = find(accountId);
        account.setCustomer(customerRestClient.getCustomerById(account.getCustomerId()));
        return account;
    }

    @Transactional(readOnly = true)
    public List<AccountOperation> listOperations(String accountId) {
        find(accountId);
        return operationRepository.findByAccountIdOrderByIdDesc(accountId);
    }

    // ------------------------------------------------------------------ opérations

    public BankAccount openAccount(Long customerId, double initialBalance, String currency, AccountType type) {
        if (customerId == null) throw new BusinessRuleException("Le client est obligatoire");
        if (initialBalance < 0) throw new BusinessRuleException("Le solde initial ne peut pas être négatif");
        if (currency == null || currency.isBlank()) throw new BusinessRuleException("La devise est obligatoire");
        if (type == null) throw new BusinessRuleException("Le type de compte est obligatoire");

        Customer customer = customerRestClient.getCustomerById(customerId);
        if (customer == null) throw new BusinessRuleException("Client introuvable : " + customerId);
        // On n'ouvre pas de compte sur la foi d'une réponse de repli
        if (customer.isUnavailable()) throw new CustomerServiceUnavailableException();

        BankAccount account = accountRepository.save(BankAccount.builder()
                .id(UUID.randomUUID().toString())
                .customerId(customerId)
                .balance(0)
                .currency(currency.trim().toUpperCase())
                .type(type)
                .createdAt(Instant.now())
                .build());
        if (initialBalance > 0) {
            record(account, OperationType.CREDIT, initialBalance, "Versement initial");
        }
        account.setCustomer(customer);
        return account;
    }

    public AccountOperation credit(String accountId, double amount, String description) {
        requirePositive(amount);
        return record(find(accountId), OperationType.CREDIT, amount, description);
    }

    public AccountOperation debit(String accountId, double amount, String description) {
        requirePositive(amount);
        BankAccount account = find(accountId);
        if (amount > account.getBalance()) {
            throw new BusinessRuleException("Solde insuffisant : " + account.getBalance() + " " + account.getCurrency());
        }
        return record(account, OperationType.DEBIT, amount, description);
    }

    /** Débit puis crédit dans la même transaction : tout réussit, ou rien n'est enregistré. */
    public void transfer(String sourceId, String destinationId, double amount) {
        requirePositive(amount);
        if (sourceId != null && sourceId.equals(destinationId)) {
            throw new BusinessRuleException("Les comptes source et destination doivent être différents");
        }
        BankAccount source = find(sourceId);
        BankAccount destination = find(destinationId);
        if (!source.getCurrency().equals(destination.getCurrency())) {
            throw new BusinessRuleException("Virement impossible entre deux devises différentes ("
                    + source.getCurrency() + " et " + destination.getCurrency() + ")");
        }
        debit(sourceId, amount, "Virement vers " + destinationId);
        credit(destinationId, amount, "Virement depuis " + sourceId);
    }

    // ------------------------------------------------------------------ interne

    private AccountOperation record(BankAccount account, OperationType type, double amount, String description) {
        account.setBalance(account.getBalance() + (type == OperationType.CREDIT ? amount : -amount));
        accountRepository.save(account);
        return operationRepository.save(AccountOperation.builder()
                .account(account)
                .type(type)
                .amount(amount)
                .description(description == null || description.isBlank() ? defaultDescription(type) : description.trim())
                .operationDate(Instant.now())
                .build());
    }

    private static String defaultDescription(OperationType type) {
        return type == OperationType.CREDIT ? "Versement" : "Retrait";
    }

    private BankAccount find(String accountId) {
        if (accountId == null) throw new AccountNotFoundException("(non renseigné)");
        return accountRepository.findById(accountId).orElseThrow(() -> new AccountNotFoundException(accountId));
    }

    private static void requirePositive(double amount) {
        if (!(amount > 0)) throw new BusinessRuleException("Le montant doit être strictement positif");
    }
}
