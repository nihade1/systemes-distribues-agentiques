package ma.enset.bankaccount.web;

import lombok.RequiredArgsConstructor;
import ma.enset.bankaccount.dto.BankAccountRequestDTO;
import ma.enset.bankaccount.dto.BankAccountResponseDTO;
import ma.enset.bankaccount.entities.BankAccount;
import ma.enset.bankaccount.entities.Customer;
import ma.enset.bankaccount.exceptions.AccountNotFoundException;
import ma.enset.bankaccount.repositories.BankAccountRepository;
import ma.enset.bankaccount.repositories.CustomerRepository;
import ma.enset.bankaccount.service.AccountService;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

import java.util.List;

/**
 * Web service GraphQL (endpoint POST /graphql, interface de test /graphiql).
 */
@Controller
@RequiredArgsConstructor
public class BankAccountGraphQLController {

    private final BankAccountRepository bankAccountRepository;
    private final CustomerRepository customerRepository;
    private final AccountService accountService;

    @QueryMapping
    public List<BankAccount> accountsList() {
        return bankAccountRepository.findAll();
    }

    @QueryMapping
    public BankAccount bankAccountById(@Argument String id) {
        return bankAccountRepository.findById(id).orElseThrow(() -> new AccountNotFoundException(id));
    }

    @QueryMapping
    public List<Customer> customers() {
        return customerRepository.findAll();
    }

    // Résout Customer.bankAccounts par une requête dédiée (évite le chargement paresseux hors session)
    @SchemaMapping(typeName = "Customer", field = "bankAccounts")
    public List<BankAccount> bankAccounts(Customer customer) {
        return bankAccountRepository.findByCustomerId(customer.getId());
    }

    @MutationMapping
    public BankAccountResponseDTO addAccount(@Argument BankAccountRequestDTO bankAccount) {
        return accountService.addAccount(bankAccount);
    }

    @MutationMapping
    public BankAccountResponseDTO updateAccount(@Argument String id, @Argument BankAccountRequestDTO bankAccount) {
        return accountService.updateAccount(id, bankAccount);
    }

    @MutationMapping
    public Boolean deleteAccount(@Argument String id) {
        accountService.deleteAccount(id);
        return true;
    }
}
