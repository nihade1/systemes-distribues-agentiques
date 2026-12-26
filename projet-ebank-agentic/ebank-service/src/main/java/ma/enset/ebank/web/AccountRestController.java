package ma.enset.ebank.web;

import lombok.RequiredArgsConstructor;
import ma.enset.ebank.entities.AccountOperation;
import ma.enset.ebank.entities.BankAccount;
import ma.enset.ebank.enums.AccountType;
import ma.enset.ebank.service.EBankService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class AccountRestController {

    private final EBankService eBankService;

    public record OpenAccountRequest(Long customerId, double initialBalance, String currency, AccountType type) {
    }

    public record OperationRequest(double amount, String description) {
    }

    public record TransferRequest(String sourceAccountId, String destinationAccountId, double amount) {
    }

    /** Tous les comptes, ou ceux d'un client (?customerId=). Chaque compte porte le détail de son client. */
    @GetMapping("/accounts")
    public List<BankAccount> accounts(@RequestParam(required = false) Long customerId) {
        return eBankService.listAccounts(customerId);
    }

    @GetMapping("/accounts/{id}")
    public BankAccount account(@PathVariable String id) {
        return eBankService.getAccount(id);
    }

    @GetMapping("/accounts/{id}/operations")
    public List<AccountOperation> operations(@PathVariable String id) {
        return eBankService.listOperations(id);
    }

    @PostMapping("/accounts")
    @ResponseStatus(HttpStatus.CREATED)
    public BankAccount open(@RequestBody OpenAccountRequest request) {
        return eBankService.openAccount(request.customerId(), request.initialBalance(), request.currency(), request.type());
    }

    @PostMapping("/accounts/{id}/credit")
    public AccountOperation credit(@PathVariable String id, @RequestBody OperationRequest request) {
        return eBankService.credit(id, request.amount(), request.description());
    }

    @PostMapping("/accounts/{id}/debit")
    public AccountOperation debit(@PathVariable String id, @RequestBody OperationRequest request) {
        return eBankService.debit(id, request.amount(), request.description());
    }

    @PostMapping("/accounts/transfer")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void transfer(@RequestBody TransferRequest request) {
        eBankService.transfer(request.sourceAccountId(), request.destinationAccountId(), request.amount());
    }
}
